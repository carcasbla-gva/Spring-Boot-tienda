package com.carcasbla.tienda.service;

import com.carcasbla.tienda.repository.AnalyticsEventRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class AnalyticsRetentionServiceTest {

    private final AnalyticsEventRepository eventRepository = mock(AnalyticsEventRepository.class);

    @Test
    void deletesEventsOlderThanTheConfiguredRetentionPeriod() {
        LocalDateTime beforeCall = LocalDateTime.now();
        new AnalyticsRetentionService(eventRepository, 30).deleteExpiredEvents();
        LocalDateTime afterCall = LocalDateTime.now();

        org.mockito.ArgumentCaptor<LocalDateTime> cutoff =
                org.mockito.ArgumentCaptor.forClass(LocalDateTime.class);
        verify(eventRepository).deleteEventsCreatedBefore(cutoff.capture());
        assertThat(cutoff.getValue()).isAfter(beforeCall.minusDays(30).minusSeconds(1));
        assertThat(cutoff.getValue()).isBefore(afterCall.minusDays(30).plusSeconds(1));
    }

    @Test
    void doesNotDeleteEventsWhenRetentionIsDisabled() {
        new AnalyticsRetentionService(eventRepository, 0).deleteExpiredEvents();

        verifyNoInteractions(eventRepository);
    }
}