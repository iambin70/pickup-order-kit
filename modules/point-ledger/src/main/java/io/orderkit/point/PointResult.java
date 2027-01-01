package io.orderkit.point;

public final class PointResult {

	private final String ownerRef;
	private final PointEntryType type;
	private final long amount;
	private final long balance;
	private final Long entryId;
	private final String referenceKey;
	private final boolean replayed;

	public PointResult(String ownerRef, PointEntryType type, long amount, long balance,
			Long entryId, String referenceKey, boolean replayed) {
		this.ownerRef = ownerRef;
		this.type = type;
		this.amount = amount;
		this.balance = balance;
		this.entryId = entryId;
		this.referenceKey = referenceKey;
		this.replayed = replayed;
	}

	public String getOwnerRef() {
		return ownerRef;
	}

	public PointEntryType getType() {
		return type;
	}

	public long getAmount() {
		return amount;
	}

	public long getBalance() {
		return balance;
	}

	public Long getEntryId() {
		return entryId;
	}

	public String getReferenceKey() {
		return referenceKey;
	}

	public boolean isReplayed() {
		return replayed;
	}
}
