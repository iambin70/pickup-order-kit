package io.orderkit.idempotency;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

/**
 * JDBC 기반 저장소. 기본 키 제약으로 동시 요청의 중복 삽입을 막는다.
 * MySQL에서는 LONGTEXT, H2(MODE=MySQL)에서는 동일 타입을 사용한다.
 */
public class JdbcIdempotencyStore implements IdempotencyStore {

	private static final RowMapper<IdempotencyRecord> ROW_MAPPER = new RowMapper<IdempotencyRecord>() {
		@Override
		public IdempotencyRecord mapRow(ResultSet rs, int rowNum) throws SQLException {
			int responseStatus = rs.getInt("response_status");
			if (rs.wasNull()) {
				responseStatus = -1;
			}
			long completedAt = rs.getLong("completed_at");
			if (rs.wasNull()) {
				completedAt = 0L;
			}
			return new IdempotencyRecord(
					rs.getString("idempotency_key"),
					rs.getString("fingerprint"),
					IdempotencyStatus.valueOf(rs.getString("status")),
					responseStatus,
					rs.getString("response_content_type"),
					rs.getString("response_body"),
					rs.getLong("created_at"),
					completedAt,
					rs.getLong("expires_at"));
		}
	};

	private final JdbcTemplate jdbc;

	public JdbcIdempotencyStore(DataSource dataSource) {
		if (dataSource == null) {
			throw new IllegalArgumentException("dataSource must not be null");
		}
		this.jdbc = new JdbcTemplate(dataSource);
	}

	@Override
	public IdempotencyRecord find(String key, long nowMillis) {
		List<IdempotencyRecord> rows;
		try {
			rows = jdbc.query("SELECT idempotency_key, fingerprint, status, response_status, "
					+ "response_content_type, response_body, created_at, completed_at, expires_at "
					+ "FROM idempotency_record WHERE idempotency_key = ?", ROW_MAPPER, key);
		} catch (EmptyResultDataAccessException e) {
			return null;
		}
		if (rows.isEmpty()) {
			return null;
		}
		IdempotencyRecord record = rows.get(0);
		if (record.getExpiresAtMillis() <= nowMillis) {
			jdbc.update("DELETE FROM idempotency_record WHERE idempotency_key = ? AND expires_at <= ?",
					key, nowMillis);
			return null;
		}
		return record;
	}

	@Override
	public boolean tryInsert(String key, String fingerprint, long nowMillis, long expiresAtMillis) {
		try {
			jdbc.update("INSERT INTO idempotency_record "
					+ "(idempotency_key, fingerprint, status, created_at, expires_at) "
					+ "VALUES (?, ?, 'IN_PROGRESS', ?, ?)",
					key, fingerprint, nowMillis, expiresAtMillis);
			return true;
		} catch (DataIntegrityViolationException e) {
			return false;
		}
	}

	@Override
	public void complete(String key, int responseStatus, String contentType, String responseBody,
			long completedAtMillis, long expiresAtMillis) {
		jdbc.update("UPDATE idempotency_record SET status = 'COMPLETED', response_status = ?, "
				+ "response_content_type = ?, response_body = ?, completed_at = ?, expires_at = ? "
				+ "WHERE idempotency_key = ? AND status = 'IN_PROGRESS'",
				responseStatus, contentType, responseBody, completedAtMillis, expiresAtMillis, key);
	}

	@Override
	public void release(String key) {
		jdbc.update("DELETE FROM idempotency_record WHERE idempotency_key = ? AND status = 'IN_PROGRESS'", key);
	}

	/**
	 * 만료된 기록을 정리한다. 주기적 정리 작업에서 호출한다.
	 */
	public int cleanupExpired(long nowMillis) {
		return jdbc.update("DELETE FROM idempotency_record WHERE expires_at <= ?", nowMillis);
	}
}
