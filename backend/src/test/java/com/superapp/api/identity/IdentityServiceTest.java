package com.superapp.api.identity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.superapp.api.identity.domain.Role;
import com.superapp.api.identity.domain.User;
import com.superapp.api.identity.dto.LoginRequest;
import com.superapp.api.identity.dto.RegisterRequest;
import com.superapp.api.identity.dto.ShippingAddressRequest;
import com.superapp.api.identity.dto.UserResponse;
import com.superapp.api.identity.repository.UserRepository;
import com.superapp.api.identity.service.AuthService;
import com.superapp.api.identity.service.UserService;
import com.superapp.api.shared.exception.DuplicateResourceException;
import com.superapp.api.shared.exception.ResourceNotFoundException;
import com.superapp.api.shared.exception.UnauthorizedException;
import com.superapp.api.shared.security.TokenService;

/** Registro, inicio de sesión y dirección (FR-01, FR-02) sin base de datos ni servidor. */
class IdentityServiceTest {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4); // rápido en pruebas
    private UserRepository users;
    private TokenService tokens;
    private AuthService auth;
    private UserService userService;
    private User carla;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        tokens = mock(TokenService.class);
        auth = new AuthService(users, encoder, tokens);
        userService = new UserService(users);
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(tokens.issue(any(), anyString(), anyCollection()))
                .thenReturn(new TokenService.IssuedToken("jwt", Instant.now().plusSeconds(1800)));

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

        assertThat(r.token()).isEqualTo("jwt");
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
    void loginWithTheRightPasswordGivesAToken() {
        var r = auth.login(new LoginRequest(" CLIENTE@superapp.test ", "Demo1234"));

        assertThat(r.token()).isEqualTo("jwt");
        verify(tokens).issue(anyLong(), anyString(), anyCollection());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSameError() {
        assertThatThrownBy(() -> auth.login(new LoginRequest("cliente@superapp.test", "mala")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Correo o contraseña incorrectos");
        assertThatThrownBy(() -> auth.login(new LoginRequest("nadie@superapp.test", "Demo1234")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Correo o contraseña incorrectos");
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
