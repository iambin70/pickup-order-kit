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

@Entity
@Table(name = "pay_refund",
		uniqueConstraints = @UniqueConstraint(name = "uk_pay_refund_idem", columnNames = "idempotency_key"))
public class PaymentRefund {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false)
	private Long paymentId;

	@Column(name = "idempotency_key", nullable = false, length = 128)
	private String idempotencyKey;

	@Column(nullable = false)
	private long amount;

	@Column(length = 255)
	private String reason;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private RefundStatus status;

	@Column(length = 128)
	private String providerRefundId;

	@Column(nullable = false)
	private long createdAtMillis;

	@Column(nullable = false)
	private long updatedAtMillis;

	protected PaymentRefund() {
	}

	PaymentRefund(Long paymentId, String idempotencyKey, long amount, String reason, long nowMillis) {
		this.paymentId = paymentId;
		this.idempotencyKey = idempotencyKey;
		this.amount = amount;
		this.reason = reason;
		this.status = RefundStatus.REQUESTED;
		this.createdAtMillis = nowMillis;
		this.updatedAtMillis = nowMillis;
	}

	void markCompleted(String providerRefundId, long nowMillis) {
		this.status = RefundStatus.COMPLETED;
		this.providerRefundId = providerRefundId;
		this.updatedAtMillis = nowMillis;
	}

	void markFailed(long nowMillis) {
		this.status = RefundStatus.FAILED;
		this.updatedAtMillis = nowMillis;
	}

	public Long getId() {
		return id;
	}

	public Long getPaymentId() {
		return paymentId;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public long getAmount() {
		return amount;
	}

	public String getReason() {
		return reason;
	}

	public RefundStatus getStatus() {
		return status;
	}

	public String getProviderRefundId() {
		return providerRefundId;
	}

	public long getCreatedAtMillis() {
		return createdAtMillis;
	}

	public long getUpdatedAtMillis() {
		return updatedAtMillis;
	}
}
