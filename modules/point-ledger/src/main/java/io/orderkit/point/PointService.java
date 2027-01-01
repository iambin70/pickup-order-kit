package io.orderkit.point;

import java.util.List;

public interface PointService {

	PointResult earn(String ownerRef, long amount, String referenceKey, String memo);

	PointResult spend(String ownerRef, long amount, String referenceKey, String memo);

	long balanceOf(String ownerRef);

	List<PointLedgerEntry> history(String ownerRef);
}
