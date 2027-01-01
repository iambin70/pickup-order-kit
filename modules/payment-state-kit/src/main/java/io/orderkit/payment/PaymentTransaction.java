package io.orderkit.payment;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import javax.persistence.Version;

@Entity
@Table(name = "pay_transaction",
		uniqueConstraints = @UniqueConstraint(name = "uk_pay_transaction_idem", columnNames = "idempotency_key"))
public class PaymentTransaction {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "order_ref", nullable = false, length = 100)
	private String orderRef;

	@Column(name = "idempotency_key", nullable = false, length = 128)
	private String idempotencyKey;

	@Column(nullable = false, length = 50)
	private String provider;

	@Column(nullable = false)
	private long amount;

	@Column(nullable = false)
	private long refundedAmount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 25)
	private PaymentStatus status;

	@Column(length = 128)
	private String providerTransactionId;

	@Column(nullable = false)
	private long createdAtMillis;

	@Column(nullable = false)
	private long updatedAtMillis;

	@Version
	private long version;

	protected PaymentTransaction() {
	}

	PaymentTransaction(String orderRef, String idempotencyKey, String provider, long amount, long nowMillis) {
		this.orderRef = orderRef;
		this.idempotencyKey = idempotencyKey;
		this.provider = provider;
		this.amount = amount;
		this.refundedAmount = 0L;
		this.status = PaymentStatus.READY;
		this.createdAtMillis = nowMillis;
		this.updatedAtMillis = nowMillis;
	}

	void markApproved(String providerTransactionId, long nowMillis) {
		this.status = PaymentStatus.APPROVED;
		this.providerTransactionId = providerTransactionId;
		this.updatedAtMillis = nowMillis;
	}

	void markFailed(long nowMillis) {
		this.status = PaymentStatus.FAILED;
		this.updatedAtMillis = nowMillis;
	}

	void reserveRefund(long refundAmount, long nowMillis) {
		if (refundAmount <= 0 || refundedAmount + refundAmount > amount) {
			throw new IllegalStateException("refund amount exceeds refundable amount");
		}
		this.refundedAmount += refundAmount;
		this.status = this.refundedAmount == this.amount ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED;
		this.updatedAtMillis = nowMillis;
	}

	void revertRefund(long refundAmount, long nowMillis) {
		this.refundedAmount -= refundAmount;
		if (this.refundedAmount < 0) {
			this.refundedAmount = 0;
		}
		this.status = this.refundedAmount == 0 ? PaymentStatus.APPROVED : PaymentStatus.PARTIALLY_REFUNDED;
		this.updatedAtMillis = nowMillis;
	}

	public Long getId() {
		return id;
	}

	public String getOrderRef() {
		return orderRef;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public String getProvider() {
		return provider;
	}

	public long getAmount() {
		return amount;
	}

	public long getRefundedAmount() {
		return refundedAmount;
	}

	public PaymentStatus getStatus() {
		return status;
	}

	public String getProviderTransactionId() {
		return providerTransactionId;
	}

	public long getCreatedAtMillis() {
		return createdAtMillis;
	}

	public long getUpdatedAtMillis() {
		return updatedAtMillis;
	}

	public long getVersion() {
		return version;
	}
}
