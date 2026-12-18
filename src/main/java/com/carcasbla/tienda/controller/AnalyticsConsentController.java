package com.carcasbla.tienda.controller;

import com.carcasbla.tienda.service.AnalyticsTrackingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AnalyticsConsentController {

    @PostMapping("/api/analytics/consent")
    public Map<String, Boolean> consent(@RequestParam boolean accepted, HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        session.setAttribute(AnalyticsTrackingService.CONSENT_ATTRIBUTE, accepted);
        if (!accepted) {
            session.removeAttribute(AnalyticsTrackingService.SESSION_KEY_ATTRIBUTE);
        }
        return Map.of("accepted", accepted);
    }

    @PostMapping("/api/analytics/consent/reset")
    public Map<String, Boolean> resetConsent(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(AnalyticsTrackingService.CONSENT_ATTRIBUTE);
            session.removeAttribute(AnalyticsTrackingService.SESSION_KEY_ATTRIBUTE);
        }
        return Map.of("accepted", false);
    }
}