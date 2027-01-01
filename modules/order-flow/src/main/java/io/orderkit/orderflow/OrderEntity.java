package io.orderkit.orderflow;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Version;

@Entity
@Table(name = "of_order")
public class OrderEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String customerRef;

	@Column(nullable = false, length = 100)
	private String storeRef;

	@Column(nullable = false)
	private long amount;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private OrderStatus status;

	@Column(nullable = false)
	private long createdAtMillis;

	@Column(nullable = false)
	private long updatedAtMillis;

	@Version
	private long version;

	protected OrderEntity() {
	}

	OrderEntity(String customerRef, String storeRef, long amount, long nowMillis) {
		this.customerRef = customerRef;
		this.storeRef = storeRef;
		this.amount = amount;
		this.status = OrderStatus.REQUESTED;
		this.createdAtMillis = nowMillis;
		this.updatedAtMillis = nowMillis;
	}

	void changeStatus(OrderStatus next, long nowMillis) {
		this.status = next;
		this.updatedAtMillis = nowMillis;
	}

	public Long getId() {
		return id;
	}

	public String getCustomerRef() {
		return customerRef;
	}

	public String getStoreRef() {
		return storeRef;
	}

	public long getAmount() {
		return amount;
	}

	public OrderStatus getStatus() {
		return status;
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
