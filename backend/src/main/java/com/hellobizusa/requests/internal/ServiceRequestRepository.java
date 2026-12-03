package com.hellobizusa.requests.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

interface ServiceRequestRepository extends JpaRepository<ServiceRequest, UUID>, JpaSpecificationExecutor<ServiceRequest> {
    List<ServiceRequest> findByOwnerIdOrderByUpdatedAtDesc(UUID ownerId);
    Optional<ServiceRequest> findFirstByTypeAndSubjectIdAndStatusInOrderByCreatedAtDesc(
        ServiceRequest.Type type, UUID subjectId, List<ServiceRequest.Status> statuses);
    Page<ServiceRequest> findAll(Pageable pageable);
    long countByStatusIn(List<ServiceRequest.Status> statuses);

    /** Next value of the request number sequence (gap-free enough for humans, never duplicated). */
    @Query(value = "select nextval('requests.request_number_seq')", nativeQuery = true)
    long nextNumber();
}
