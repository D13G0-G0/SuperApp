package com.superapp.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.superapp.api.catalog.domain.ListingStatus;
import com.superapp.api.catalog.repository.ListingRepository;
import com.superapp.api.identity.domain.Role;
import com.superapp.api.identity.repository.UserRepository;
import com.superapp.api.logistics.domain.RouteFee;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * Arranca la app con las migraciones de Flyway y ddl-auto=validate:
 * si una entidad no coincide con las tablas, esta prueba falla.
 */
@SpringBootTest
@ActiveProfiles("test")
class SuperappApiApplicationTests {

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private ListingRepository listingRepository;

	@Test
	void contextLoads() {
	}

	@Test
	void seedHasOneAccountPerRole() {
		assertThat(userRepository.findAll()).filteredOn(u -> u.getEmail().endsWith("@superapp.test")).hasSize(4);
		assertThat(userRepository.findByEmailIgnoreCase("admin@superapp.test")).get()
				.satisfies(u -> assertThat(u.getRoles()).containsExactly(Role.ADMIN));
		assertThat(userRepository.findByEmailIgnoreCase("vendedor@superapp.test")).get()
				.satisfies(u -> assertThat(u.getRoles()).containsExactlyInAnyOrder(Role.CUSTOMER, Role.SELLER));
		assertThat(userRepository.findByEmailIgnoreCase("conductor@superapp.test")).get()
				.satisfies(u -> assertThat(u.getRoles()).containsExactly(Role.DRIVER));
	}

	@Test
	void seedHasSixPublishedListings() {
		Long seller = userRepository.findByEmailIgnoreCase("vendedor@superapp.test").orElseThrow().getId();
		assertThat(listingRepository.findAll())
				.filteredOn(l -> l.getSeller().getId().equals(seller))
				.hasSize(6)
				.allSatisfy(l -> assertThat(l.getStatus()).isEqualTo(ListingStatus.PUBLISHED));
	}

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void demoSeedIsRichAndCoversEveryState() {
		assertThat(userRepository.findAll()).filteredOn(u -> u.getEmail().endsWith("@demo.superapp.test")).hasSize(6);
		assertThat(jdbc.queryForList("SELECT DISTINCT status FROM listings", String.class))
				.contains("PUBLISHED", "SOLD", "DELETED");
		assertThat(jdbc.queryForList("SELECT DISTINCT status FROM orders", String.class))
				.containsExactlyInAnyOrder("PAID", "SHIPPED", "DELIVERED", "CANCELLED");
		assertThat(jdbc.queryForList("SELECT DISTINCT status FROM delivery_orders", String.class))
				.contains("PENDING", "ACCEPTED", "DELIVERED");
	}

	@Test
	void everyWalletBalanceIsTheSumOfItsMovements() {
		List<Map<String, Object>> wrong = jdbc.queryForList("""
				SELECT a.id FROM wallet_accounts a
				LEFT JOIN wallet_movements m ON m.wallet_id = a.id
				GROUP BY a.id, a.balance
				HAVING a.balance <> COALESCE(SUM(CASE WHEN m.type = 'PAYMENT' THEN -m.amount ELSE m.amount END), 0)""");
		assertThat(wrong).isEmpty();
	}

	@Test
	void seededDeliveryFeesFollowTheRouteRule() {
		jdbc.query("SELECT pickup_address, delivery_address, delivery_fee, distance_km FROM delivery_orders", rs -> {
			RouteFee.Quote q = RouteFee.quote(rs.getString(1), rs.getString(2));
			assertThat(rs.getBigDecimal(3)).as(rs.getString(1)).isEqualByComparingTo(q.fee());
			BigDecimal km = rs.getBigDecimal(4);
			if (q.distanceKm() == null) {
				assertThat(km).isNull();
			} else {
				assertThat(km).isEqualByComparingTo(q.distanceKm());
			}
		});
	}
}
