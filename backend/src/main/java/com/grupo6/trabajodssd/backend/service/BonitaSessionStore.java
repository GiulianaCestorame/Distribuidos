package com.grupo6.trabajodssd.backend.service;

import com.grupo6.trabajodssd.backend.jwt.JwtUtil;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class BonitaSessionStore {

    private final Map<String, Session> sessions = new ConcurrentHashMap<>();
    private final JwtUtil jwtUtil;
    private final BonitaService bonitaService;

    public BonitaSessionStore(JwtUtil jwtUtil, BonitaService bonitaService) {
        this.jwtUtil = jwtUtil;
        this.bonitaService = bonitaService;
    }

    public void register(String sessionId, HttpHeaders bonitaSession, Date expiresAt) {
        removeExpiredSessions();
        HttpHeaders storedHeaders = new HttpHeaders();
        storedHeaders.putAll(bonitaSession);
        sessions.put(sessionId, new Session(storedHeaders, expiresAt));
    }

    public HttpHeaders getSessionForToken(String authorizationHeader) {
        removeExpiredSessions();
        String token = jwtUtil.extractToken(authorizationHeader);
        String sessionId = jwtUtil.extractSessionId(token);
        Session session = sessions.get(sessionId);
        if (session == null) {
            throw new IllegalStateException("La sesión de Bonita no está disponible. Inicie sesión nuevamente.");
        }
        return session.headers();
    }

    private void removeExpiredSessions() {
        Date now = new Date();
        sessions.forEach((sessionId, session) -> {
            if (!session.expiresAt().after(now) && sessions.remove(sessionId, session)) {
                bonitaService.logout(session.headers());
            }
        });
    }

    private record Session(HttpHeaders headers, Date expiresAt) {
    }
}
