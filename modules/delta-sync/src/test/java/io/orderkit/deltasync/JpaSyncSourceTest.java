package io.orderkit.deltasync;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;

@RunWith(SpringJUnit4ClassRunner.class)
@ContextConfiguration(classes = SyncTestConfig.class)
public class JpaSyncSourceTest {

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private JpaSyncSource<TestCatalogItem> source() {
		return new JpaSyncSource<TestCatalogItem>(entityManagerFactory, TestCatalogItem.class);
	}

	@Test
	public void ordersByUtimeAndIdAndRespectsLimit() {
		long base = 1000L;
		Long b = insert("b", base + 20, false);
		final Long a = insert("a", base + 20, false);
		Long c = insert("c", base + 30, false);
		Long d = insert("d", base + 10, false);

		List<TestCatalogItem> firstPage = source().findChanged(SyncCursor.of(base - 1, 0L), 3);
		assertEquals(3, firstPage.size());
		assertEquals("d", firstPage.get(0).getName());
		assertEquals("b", firstPage.get(1).getName());
		assertEquals("a", firstPage.get(2).getName());

		SyncCursor afterTie = SyncCursor.of(base + 20, b.longValue());
		List<TestCatalogItem> rest = source().findChanged(afterTie, 10);
		assertEquals(2, rest.size());
		assertEquals(a, rest.get(0).getId());
		assertEquals(c, rest.get(1).getId());

		List<TestCatalogItem> fromTieId = source().findChanged(SyncCursor.of(base + 20, a.longValue()), 10);
		assertEquals(1, fromTieId.size());
		assertEquals(c, fromTieId.get(0).getId());
		assertTrue(b.longValue() < d.longValue());
	}

	@Test
	public void pagesWithDeltaSyncServiceAndSerializesJson() throws Exception {
		long base = 9000L;
		insert("p1", base, false);
		Long p2 = insert("p2", base, false);
		insert("p3", base + 1, false);
		insert("p4", base + 2, true);

		DeltaSyncService service = new DeltaSyncService();
		Set<Long> seen = new HashSet<Long>();
		String cursor = SyncCursor.of(base - 1, 0L).asString();
		int pages = 0;
		SyncPage<TestCatalogItem> page;
		do {
			page = service.fetch(source(), cursor, 2);
			pages++;
			for (TestCatalogItem item : page.getItems()) {
				seen.add(item.getId());
			}
			cursor = page.getNextCursor();
		} while (page.isHasMore());

		assertEquals(4, seen.size());
		assertTrue(seen.contains(p2));
		assertEquals(2, pages);

		String json = new ObjectMapper().writeValueAsString(page);
		assertTrue(json.contains("\"items\""));
		assertTrue(json.contains("\"nextCursor\""));
		assertTrue(json.contains("\"hasMore\""));
		assertTrue(json.contains("\"serverTimeMillis\""));
		assertTrue(json.contains("\"deleted\""));
	}

	private Long insert(final String name, final long utime, final boolean deleted) {
		EntityManager em = entityManagerFactory.createEntityManager();
		try {
			em.getTransaction().begin();
			TestCatalogItem item = new TestCatalogItem(name, utime, deleted);
			em.persist(item);
			em.flush();
			Long id = item.getId();
			em.getTransaction().commit();
			return id;
		} finally {
			em.close();
		}
	}
}
