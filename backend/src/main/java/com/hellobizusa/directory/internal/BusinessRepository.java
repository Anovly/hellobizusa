package com.hellobizusa.directory.internal;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

interface BusinessRepository extends JpaRepository<Business, UUID>, JpaSpecificationExecutor<Business> {
    List<Business> findByOwnerIdOrderByCreatedAtDesc(UUID ownerId);
    List<Business> findByStatus(Business.Status status);
    long countByStatus(Business.Status status);

    @Query("select b.status, count(b) from Business b group by b.status")
    List<Object[]> countGroupedByStatus();

    @Query("select b.state, b.city, count(b) from Business b where b.status = com.hellobizusa.directory.internal.Business.Status.PUBLISHED and b.online = false group by b.state, b.city order by b.state, b.city")
    List<Object[]> liveCities();
}
