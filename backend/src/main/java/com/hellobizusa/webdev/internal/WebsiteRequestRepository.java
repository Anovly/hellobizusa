package com.hellobizusa.webdev.internal;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

interface WebsiteRequestRepository extends JpaRepository<WebsiteRequest, UUID>, JpaSpecificationExecutor<WebsiteRequest> {
    List<WebsiteRequest> findTop200ByOrderByCreatedAtDesc();
    long countByStatus(String status);
}
