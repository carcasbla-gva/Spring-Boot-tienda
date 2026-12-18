package com.carcasbla.tienda.service;

import com.carcasbla.tienda.repository.AnalyticsEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AnalyticsRetentionService {

    private final AnalyticsEventRepository eventRepository;
    private final long retentionDays;

    public AnalyticsRetentionService(AnalyticsEventRepository eventRepository,
                                     @Value("${app.analytics.retention-days:90}") long retentionDays) {
        this.eventRepository = eventRepository;
        this.retentionDays = retentionDays;
    }

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void deleteExpiredEvents() {
        if (retentionDays > 0) {
            eventRepository.deleteEventsCreatedBefore(LocalDateTime.now().minusDays(retentionDays));
        }
    }
}