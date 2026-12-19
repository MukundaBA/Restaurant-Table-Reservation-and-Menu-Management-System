package com.bmsce.restaurantreservation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Set;
import java.util.stream.Collectors;

import javax.sql.DataSource;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.metamodel.Attribute.PersistentAttributeType;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.Metamodel;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.bmsce.restaurantreservation.entity.Customer;
import com.bmsce.restaurantreservation.entity.DiningTable;
import com.bmsce.restaurantreservation.entity.MenuCategory;
import com.bmsce.restaurantreservation.entity.MenuItem;
import com.bmsce.restaurantreservation.entity.Reservation;

@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DB_USERNAME", matches = ".+")
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".*")
class RestaurantReservationApplicationTests {

	@Test
	void connectsToMySql(@Autowired DataSource dataSource) throws SQLException {
		try (Connection connection = dataSource.getConnection()) {
			assertTrue(connection.isValid(5));
		}
	}

	@Test
	void recognizesExactlyFiveEntities(@Autowired EntityManagerFactory factory) {
		var entities = factory.getMetamodel().getEntities().stream()
				.map(EntityType::getJavaType)
				.collect(Collectors.toSet());

		assertEquals(Set.of(MenuCategory.class, MenuItem.class, DiningTable.class,
				Customer.class, Reservation.class), entities);
	}

	@Test
	void mapsRequiredRelationships(@Autowired EntityManagerFactory factory) {
		Metamodel model = factory.getMetamodel();
		assertManyToOne(model.entity(MenuItem.class), "category", MenuCategory.class);
		assertManyToOne(model.entity(Reservation.class), "customer", Customer.class);
		assertManyToOne(model.entity(Reservation.class), "diningTable", DiningTable.class);
	}

	private void assertManyToOne(EntityType<?> owner, String field, Class<?> target) {
		var relationship = owner.getSingularAttribute(field, target);
		assertEquals(PersistentAttributeType.MANY_TO_ONE, relationship.getPersistentAttributeType());
		assertFalse(relationship.isOptional());
	}

	@Test
	void usesAutoIncrementPrimaryKeys(@Autowired JdbcTemplate jdbc) {
		var keys = jdbc.queryForList("""
				SELECT CONCAT(TABLE_NAME, '.', COLUMN_NAME)
				FROM information_schema.COLUMNS
				WHERE TABLE_SCHEMA = DATABASE() AND COLUMN_KEY = 'PRI'
				  AND DATA_TYPE = 'int' AND EXTRA = 'auto_increment'
				""", String.class);

		assertThat(keys).containsExactlyInAnyOrder(
				"menu_categories.category_id", "menu_items.item_id", "dining_tables.table_id",
				"customers.customer_id", "reservations.reservation_id");
	}

	@Test
	void foreignKeysProtectReferencedRecords(@Autowired JdbcTemplate jdbc) {
		var references = jdbc.queryForList("""
				SELECT CONCAT(k.TABLE_NAME, '.', k.COLUMN_NAME, ' -> ',
				              k.REFERENCED_TABLE_NAME, '.', k.REFERENCED_COLUMN_NAME)
				FROM information_schema.KEY_COLUMN_USAGE k
				JOIN information_schema.REFERENTIAL_CONSTRAINTS r
				  USING (CONSTRAINT_SCHEMA, TABLE_NAME, CONSTRAINT_NAME)
				WHERE k.CONSTRAINT_SCHEMA = DATABASE() AND k.REFERENCED_TABLE_SCHEMA = DATABASE()
				  AND r.DELETE_RULE IN ('RESTRICT', 'NO ACTION')
				""", String.class);

		assertThat(references).containsExactlyInAnyOrder(
				"menu_items.category_id -> menu_categories.category_id",
				"reservations.customer_id -> customers.customer_id",
				"reservations.table_id -> dining_tables.table_id");
	}

}
