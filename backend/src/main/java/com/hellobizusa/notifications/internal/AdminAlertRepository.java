package com.hellobizusa.notifications.internal;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface AdminAlertRepository extends JpaRepository<AdminAlert, UUID> {
    List<AdminAlert> findTop100ByOrderByCreatedAtDesc();
    List<AdminAlert> findTop100ByReadFalseOrderByCreatedAtDesc();
    long countByReadFalse();

    @Modifying
    @Query("update AdminAlert a set a.read = true where a.read = false")
    int markAllRead();
}
