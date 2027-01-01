package io.orderkit.deltasync;

import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.TypedQuery;
import javax.persistence.criteria.CriteriaBuilder;
import javax.persistence.criteria.CriteriaQuery;
import javax.persistence.criteria.Path;
import javax.persistence.criteria.Predicate;
import javax.persistence.criteria.Root;

/**
 * JPA Criteria 기반 변경분 조회 소스.
 *
 * 대상 엔티티는 {@link Syncable}을 구현하고 id(Long), utime(long) 필드를 매핑하고 있어야 한다.
 * 조건: (utime > cursor.utime) OR (utime = cursor.utime AND id > cursor.id)
 * 정렬: utime ASC, id ASC
 */
public class JpaSyncSource<T extends Syncable> implements SyncSource<T> {

	private final EntityManagerFactory entityManagerFactory;
	private final Class<T> entityType;

	public JpaSyncSource(EntityManagerFactory entityManagerFactory, Class<T> entityType) {
		if (entityManagerFactory == null) {
			throw new IllegalArgumentException("entityManagerFactory must not be null");
		}
		if (entityType == null) {
			throw new IllegalArgumentException("entityType must not be null");
		}
		this.entityManagerFactory = entityManagerFactory;
		this.entityType = entityType;
	}

	@Override
	public List<T> findChanged(SyncCursor after, int limitPlusOne) {
		if (after == null) {
			after = SyncCursor.FIRST;
		}
		if (limitPlusOne <= 0) {
			throw new IllegalArgumentException("limitPlusOne must be positive");
		}
		EntityManager em = entityManagerFactory.createEntityManager();
		try {
			CriteriaBuilder cb = em.getCriteriaBuilder();
			CriteriaQuery<T> query = cb.createQuery(entityType);
			Root<T> root = query.from(entityType);
			Path<Long> id = root.get("id");
			Path<Long> utime = root.get("utime");
			Long cursorUtime = Long.valueOf(after.getUtime());
			Long cursorId = Long.valueOf(after.getId());
			Predicate changed = cb.or(
					cb.greaterThan(utime, cursorUtime),
					cb.and(cb.equal(utime, cursorUtime), cb.greaterThan(id, cursorId)));
			query.select(root).where(changed).orderBy(cb.asc(utime), cb.asc(id));
			TypedQuery<T> typed = em.createQuery(query);
			typed.setMaxResults(limitPlusOne);
			return typed.getResultList();
		} finally {
			em.close();
		}
	}
}
