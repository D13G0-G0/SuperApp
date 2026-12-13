package com.superapp.api.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.superapp.api.identity.domain.Role;
import com.superapp.api.identity.domain.User;
import com.superapp.api.identity.dto.RegisterRequest;
import com.superapp.api.identity.dto.ShippingAddressRequest;
import com.superapp.api.identity.dto.UserResponse;
import com.superapp.api.identity.repository.UserRepository;
import com.superapp.api.identity.service.AuthService;
import com.superapp.api.identity.service.UserService;
import com.superapp.api.shared.exception.DuplicateResourceException;
import com.superapp.api.shared.exception.ResourceNotFoundException;
import com.superapp.api.shared.security.DatabaseUserDetailsService;
import com.superapp.api.shared.security.SessionUser;

/** Registro, inicio de sesión y dirección (FR-01, FR-02) sin base de datos ni servidor. */
class IdentityServiceTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4); // rápido en pruebas
    private UserRepository users;
    private AuthService auth;
    private UserService userService;
    private User carla;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        auth = new AuthService(users, encoder);
        userService = new UserService(users);
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        carla = new User();
        carla.setId(1L);
        carla.setFullName("Carla");
        carla.setEmail("cliente@superapp.test");
        carla.setPasswordHash(encoder.encode("Demo1234"));
        carla.setRoles(Set.of(Role.CUSTOMER));
        carla.setShippingAddressLine("Calle 45 # 30-12");
        carla.setShippingCity("Bogotá");
        when(users.findById(1L)).thenReturn(Optional.of(carla));
        when(users.findByEmailIgnoreCase("cliente@superapp.test")).thenReturn(Optional.of(carla));
    }

    @Test
    void registerNormalizesTheEmailAndHashesThePassword() {
        var r = auth.register(new RegisterRequest(" Ana ", " Ana@Correo.COM ", "Secreta123",
                Set.of(Role.CUSTOMER, Role.SELLER)));

        assertThat(r.email()).isEqualTo("ana@correo.com");
        verify(users).save(org.mockito.ArgumentMatchers.argThat(u -> u.getEmail().equals("ana@correo.com")
                && u.getFullName().equals("Ana")
                && encoder.matches("Secreta123", u.getPasswordHash())
                && u.getRoles().containsAll(Set.of(Role.CUSTOMER, Role.SELLER))));
    }

    @Test
    void registerRejectsAdminAndDuplicates() {
        assertThatThrownBy(() -> auth.register(new RegisterRequest("X", "x@x.co", "Secreta123", Set.of(Role.ADMIN))))
                .hasMessageContaining("ADMIN");

        when(users.existsByEmailIgnoreCase("cliente@superapp.test")).thenReturn(true);
        assertThatThrownBy(() -> auth.register(
                new RegisterRequest("Otra", "Cliente@SuperApp.test", "Secreta123", Set.of(Role.CUSTOMER))))
                .isInstanceOf(DuplicateResourceException.class);
        verify(users, never()).save(any());
    }

    @Test
    void loginLoadsTheUserWithItsRolesAndHash() {
        when(users.findByEmailIgnoreCase("CLIENTE@superapp.test")).thenReturn(Optional.of(carla));
        var login = new DatabaseUserDetailsService(users).loadUserByUsername(" CLIENTE@superapp.test ");

        assertThat(login).isInstanceOf(SessionUser.class);
        assertThat(((SessionUser) login).id()).isEqualTo(1L);
        assertThat(login.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_CUSTOMER");
        assertThat(encoder.matches("Demo1234", login.getPassword())).isTrue();
    }

    @Test
    void unknownEmailCannotLogIn() {
        assertThatThrownBy(() -> new DatabaseUserDetailsService(users).loadUserByUsername("nadie@superapp.test"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void patchChangesOnlyTheFieldsSent() {
        UserResponse r = userService.updateShippingAddress(1L,
                new ShippingAddressRequest(null, null, "Cundinamarca", "111321", "Colombia"));

        assertThat(carla.getShippingAddressLine()).isEqualTo("Calle 45 # 30-12");
        assertThat(carla.getShippingCity()).isEqualTo("Bogotá");
        assertThat(carla.getShippingState()).isEqualTo("Cundinamarca");
        assertThat(carla.getShippingPostalCode()).isEqualTo("111321");
        assertThat(carla.getShippingCountry()).isEqualTo("Colombia");
        assertThat(r).isNotNull();

        userService.updateShippingAddress(1L, new ShippingAddressRequest("Carrera 7 # 72-41", "Medellín", null, null, null));
        assertThat(carla.getShippingAddressLine()).isEqualTo("Carrera 7 # 72-41");
        assertThat(carla.getShippingCity()).isEqualTo("Medellín");
        assertThat(carla.getShippingState()).isEqualTo("Cundinamarca");
    }

    @Test
    void getUserAndUnknownUser() {
        assertThat(userService.getUser(1L)).isNotNull();
        assertThatThrownBy(() -> userService.getUser(404L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
