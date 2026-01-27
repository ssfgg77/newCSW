package com.example.schwab.oauth;

import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class OAuthStateService {

    private static final String SESSION_KEY = "OAUTH_STATES";

    private final long stateTtlSeconds;

    public OAuthStateService(@Value("${schwab.oauth.state-ttl-seconds:300}") long stateTtlSeconds) {
        this.stateTtlSeconds = stateTtlSeconds;
    }

    public String createState(HttpSession session) {
        Map<String, Instant> states = getStateMap(session);
        String state = UUID.randomUUID().toString();
        states.put(state, Instant.now());
        session.setAttribute(SESSION_KEY, states);
        return state;
    }

    public boolean consumeState(HttpSession session, String state) {
        Map<String, Instant> states = getStateMap(session);
        Instant createdAt = states.remove(state);
        session.setAttribute(SESSION_KEY, states);
        if (createdAt == null) {
            return false;
        }
        if (stateTtlSeconds <= 0) {
            return true;
        }
        return createdAt.isAfter(Instant.now().minusSeconds(stateTtlSeconds));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Instant> getStateMap(HttpSession session) {
        Object existing = session.getAttribute(SESSION_KEY);
        if (existing instanceof Map<?, ?>) {
            return (Map<String, Instant>) existing;
        }
        return new HashMap<>();
    }
}
