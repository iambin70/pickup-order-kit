package io.orderkit.point;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;

/**
 * 포인트 원장 이력. 생성 후 변경하지 않는다(append-only).
 */
@Entity
@Table(name = "pl_ledger_entry",
		uniqueConstraints = @UniqueConstraint(name = "uk_pl_ledger_reference", columnNames = "reference_key"))
public class PointLedgerEntry {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "owner_ref", nullable = false, length = 100)
	private String ownerRef;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private PointEntryType type;

	@Column(nullable = false)
	private long amount;

	@Column(nullable = false)
	private long balanceAfter;

	@Column(name = "reference_key", nullable = false, length = 128)
	private String referenceKey;

	@Column(length = 255)
	private String memo;

	@Column(nullable = false)
	private long createdAtMillis;

	protected PointLedgerEntry() {
	}

	PointLedgerEntry(String ownerRef, PointEntryType type, long amount, long balanceAfter,
			String referenceKey, String memo, long createdAtMillis) {
		this.ownerRef = ownerRef;
		this.type = type;
		this.amount = amount;
		this.balanceAfter = balanceAfter;
		this.referenceKey = referenceKey;
		this.memo = memo;
		this.createdAtMillis = createdAtMillis;
	}

	public Long getId() {
		return id;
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

	public long getBalanceAfter() {
		return balanceAfter;
	}

	public String getReferenceKey() {
		return referenceKey;
	}

	public String getMemo() {
		return memo;
	}

	public long getCreatedAtMillis() {
		return createdAtMillis;
	}
}
