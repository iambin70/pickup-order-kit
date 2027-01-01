package io.orderkit.idempotency;

public interface IdempotencyStore {

	/**
	 * 키로 기록을 찾는다. 만료된 기록은 제거하고 null을 반환한다.
	 */
	IdempotencyRecord find(String key, long nowMillis);

	/**
	 * 키가 없을 때만 IN_PROGRESS 기록을 원자적으로 삽입한다.
	 *
	 * @return 삽입에 성공하면 true, 이미 키가 있으면 false
	 */
	boolean tryInsert(String key, String fingerprint, long nowMillis, long expiresAtMillis);

	/**
	 * IN_PROGRESS 기록을 완료 상태와 응답 내용으로 바꾼다.
	 */
	void complete(String key, int responseStatus, String contentType, String responseBody,
			long completedAtMillis, long expiresAtMillis);

	/**
	 * IN_PROGRESS 기록을 지운다. 처리 중 오류가 나 재시도를 허용해야 할 때 사용한다.
	 */
	void release(String key);
}
