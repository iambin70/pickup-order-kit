package io.orderkit.point;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PointAccountRepository extends JpaRepository<PointAccount, Long> {

	PointAccount findByOwnerRef(String ownerRef);
}
