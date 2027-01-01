package io.orderkit.point;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import javax.persistence.Version;

@Entity
@Table(name = "pl_account",
		uniqueConstraints = @UniqueConstraint(name = "uk_pl_account_owner", columnNames = "owner_ref"))
public class PointAccount {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "owner_ref", nullable = false, length = 100)
	private String ownerRef;

	@Column(nullable = false)
	private long balance;

	@Column(nullable = false)
	private long updatedAtMillis;

	@Version
	private long version;

	protected PointAccount() {
	}

	PointAccount(String ownerRef, long nowMillis) {
		this.ownerRef = ownerRef;
		this.balance = 0L;
		this.updatedAtMillis = nowMillis;
	}

	void add(long amount, long nowMillis) {
		this.balance += amount;
		this.updatedAtMillis = nowMillis;
	}

	void subtract(long amount, long nowMillis) {
		this.balance -= amount;
		this.updatedAtMillis = nowMillis;
	}

	public Long getId() {
		return id;
	}

	public String getOwnerRef() {
		return ownerRef;
	}

	public long getBalance() {
		return balance;
	}

	public long getUpdatedAtMillis() {
		return updatedAtMillis;
	}

	public long getVersion() {
		return version;
	}
}
