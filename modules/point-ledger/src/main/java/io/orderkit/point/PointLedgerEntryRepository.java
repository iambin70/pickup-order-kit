package io.orderkit.point;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PointLedgerEntryRepository extends JpaRepository<PointLedgerEntry, Long> {

	PointLedgerEntry findByReferenceKey(String referenceKey);

	List<PointLedgerEntry> findByOwnerRefOrderByIdAsc(String ownerRef);
}
