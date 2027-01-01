package io.orderkit.idempotency;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.InputStream;
import java.util.Scanner;

import org.junit.Before;
import org.junit.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

public class JdbcIdempotencyStoreTest {

	private JdbcIdempotencyStore store;

	@Before
	public void setUp() throws Exception {
		DriverManagerDataSource dataSource = new DriverManagerDataSource();
		dataSource.setDriverClassName("org.h2.Driver");
		dataSource.setUrl("jdbc:h2:mem:idempotency-" + System.nanoTime() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
		dataSource.setUsername("sa");
		dataSource.setPassword("");
		InputStream schema = new ClassPathResource("io/orderkit/idempotency/schema.sql").getInputStream();
		String sql;
		try {
			sql = new Scanner(schema, "UTF-8").useDelimiter("\\A").next();
		} finally {
			schema.close();
		}
		new JdbcTemplate(dataSource).execute(sql.trim().replaceAll(";$", ""));
		store = new JdbcIdempotencyStore(dataSource);
	}

	@Test
	public void insertsAndFindsInProgress() {
		assertTrue(store.tryInsert("key-0001", "fp-1", 1000L, 5000L));
		assertFalse(store.tryInsert("key-0001", "fp-1", 1100L, 5000L));

		IdempotencyRecord record = store.find("key-0001", 1500L);
		assertNotNull(record);
		assertEquals(IdempotencyStatus.IN_PROGRESS, record.getStatus());
		assertEquals(-1, record.getResponseStatus());
		assertEquals(0L, record.getCompletedAtMillis());
	}

	@Test
	public void completesRecordAndReplaysFields() {
		store.tryInsert("key-0001", "fp-1", 1000L, 5000L);
		store.complete("key-0001", 201, "application/json;charset=UTF-8", "{\"id\":7}", 1200L, 9000L);

		IdempotencyRecord record = store.find("key-0001", 1500L);
		assertEquals(IdempotencyStatus.COMPLETED, record.getStatus());
		assertEquals(201, record.getResponseStatus());
		assertEquals("application/json;charset=UTF-8", record.getResponseContentType());
		assertEquals("{\"id\":7}", record.getResponseBody());
		assertEquals(1200L, record.getCompletedAtMillis());
		assertEquals(9000L, record.getExpiresAtMillis());
	}

	@Test
	public void expiredRecordIsRemovedAndReusable() {
		store.tryInsert("key-0001", "fp-1", 1000L, 2000L);

		assertNull(store.find("key-0001", 2000L));
		assertTrue(store.tryInsert("key-0001", "fp-1", 2000L, 3000L));
		assertEquals(0, store.cleanupExpired(2500L));
		assertEquals(1, store.cleanupExpired(3000L));
	}
}
