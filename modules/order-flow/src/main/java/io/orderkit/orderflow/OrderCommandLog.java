package io.orderkit.orderflow;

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
 * 멱등 키별 명령 처리 결과 기록. 같은 키로 재요청이 오면 저장된 결과 상태를 그대로 돌려준다.
 */
@Entity
@Table(name = "of_command_log",
		uniqueConstraints = @UniqueConstraint(name = "uk_of_command_log_key", columnNames = "idempotency_key"))
public class OrderCommandLog {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "idempotency_key", nullable = false, length = 128)
	private String idempotencyKey;

	@Column(nullable = false)
	private Long orderId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private OrderCommand command;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private OrderActor actor;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private OrderStatus resultStatus;

	@Column(nullable = false)
	private long createdAtMillis;

	protected OrderCommandLog() {
	}

	OrderCommandLog(String idempotencyKey, Long orderId, OrderCommand command, OrderActor actor,
			OrderStatus resultStatus, long createdAtMillis) {
		this.idempotencyKey = idempotencyKey;
		this.orderId = orderId;
		this.command = command;
		this.actor = actor;
		this.resultStatus = resultStatus;
		this.createdAtMillis = createdAtMillis;
	}

	public Long getId() {
		return id;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public Long getOrderId() {
		return orderId;
	}

	public OrderCommand getCommand() {
		return command;
	}

	public OrderActor getActor() {
		return actor;
	}

	public OrderStatus getResultStatus() {
		return resultStatus;
	}

	public long getCreatedAtMillis() {
		return createdAtMillis;
	}
}
