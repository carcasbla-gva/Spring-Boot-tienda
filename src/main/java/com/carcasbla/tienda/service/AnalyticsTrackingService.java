package com.carcasbla.tienda.service;

import com.carcasbla.tienda.model.AnalyticsEvent;
import com.carcasbla.tienda.model.AnalyticsEventType;
import com.carcasbla.tienda.repository.AnalyticsEventRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AnalyticsTrackingService {

    public static final String CONSENT_ATTRIBUTE = "analyticsConsent";
    public static final String SESSION_KEY_ATTRIBUTE = "analyticsSessionKey";

    private final AnalyticsEventRepository eventRepository;

    public AnalyticsTrackingService(AnalyticsEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    public void record(HttpServletRequest request, AnalyticsEventType eventType, Long productId) {
        String sessionKey = getSessionKey(request);
        if (sessionKey != null) {
            eventRepository.save(new AnalyticsEvent(sessionKey, eventType, productId));
        }
    }

    public String getSessionKey(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !Boolean.TRUE.equals(session.getAttribute(CONSENT_ATTRIBUTE))) {
            return null;
        }

        String sessionKey = (String) session.getAttribute(SESSION_KEY_ATTRIBUTE);
        if (sessionKey == null) {
            sessionKey = UUID.randomUUID().toString();
            session.setAttribute(SESSION_KEY_ATTRIBUTE, sessionKey);
        }
        return sessionKey;
    }
}