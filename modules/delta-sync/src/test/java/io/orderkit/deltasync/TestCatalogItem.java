package io.orderkit.deltasync;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;

@Entity
@Table(name = "ds_catalog_item")
public class TestCatalogItem implements Syncable {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false)
	private long utime;

	@Column(nullable = false)
	private boolean deleted;

	protected TestCatalogItem() {
	}

	public TestCatalogItem(String name, long utime, boolean deleted) {
		this.name = name;
		this.utime = utime;
		this.deleted = deleted;
	}

	@Override
	public Long getId() {
		return id;
	}

	@Override
	public long getUtime() {
		return utime;
	}

	@Override
	public boolean isDeleted() {
		return deleted;
	}

	public String getName() {
		return name;
	}
}
