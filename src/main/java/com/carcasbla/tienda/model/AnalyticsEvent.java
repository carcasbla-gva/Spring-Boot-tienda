package com.carcasbla.tienda.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "analytics_event", indexes = {
        @Index(name = "idx_analytics_event_session_date", columnList = "session_key, created_at"),
        @Index(name = "idx_analytics_event_type_date", columnList = "event_type, created_at")
})
public class AnalyticsEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_key", nullable = false, length = 36)
    private String sessionKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 32)
    private AnalyticsEventType eventType;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected AnalyticsEvent() {
    }

    public AnalyticsEvent(String sessionKey, AnalyticsEventType eventType, Long productId) {
        this(sessionKey, eventType, productId, LocalDateTime.now());
    }

    public AnalyticsEvent(String sessionKey, AnalyticsEventType eventType, Long productId, LocalDateTime createdAt) {
        this.sessionKey = sessionKey;
        this.eventType = eventType;
        this.productId = productId;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getSessionKey() {
        return sessionKey;
    }

    public AnalyticsEventType getEventType() {
        return eventType;
    }

    public Long getProductId() {
        return productId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}