package com.carcasbla.tienda.repository;

import com.carcasbla.tienda.model.AnalyticsEvent;
import com.carcasbla.tienda.model.AnalyticsEventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AnalyticsEventRepository extends JpaRepository<AnalyticsEvent, Long> {

    List<AnalyticsEvent> findTop100BySessionKeyAndCreatedAtAfterOrderByCreatedAtDesc(
            String sessionKey, LocalDateTime createdAt);

    @Query("SELECT COUNT(DISTINCT e.sessionKey) FROM AnalyticsEvent e WHERE e.createdAt >= :since")
    long countDistinctSessionsSince(@Param("since") LocalDateTime since);

    @Query("SELECT COUNT(DISTINCT e.sessionKey) FROM AnalyticsEvent e " +
            "WHERE e.eventType = :eventType AND e.createdAt >= :since")
    long countDistinctSessionsByEventSince(@Param("eventType") AnalyticsEventType eventType,
                                           @Param("since") LocalDateTime since);

    @Modifying
    @Query("DELETE FROM AnalyticsEvent e WHERE e.createdAt < :before")
    void deleteEventsCreatedBefore(@Param("before") LocalDateTime before);
}