package io.orderkit.deltasync;

/**
 * 증분 동기화 대상 엔티티가 구현하는 계약.
 *
 * utime은 행이 변경될 때마다 갱신되는 값(보통 epoch millis)이고, deleted는 삭제 표식(tombstone)이다.
 */
public interface Syncable {

	Long getId();

	long getUtime();

	boolean isDeleted();
}
