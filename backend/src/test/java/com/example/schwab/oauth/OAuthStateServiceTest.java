package com.example.schwab.oauth;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;

class OAuthStateServiceTest {

    @Test
    void stateIsOneTime() {
        OAuthStateService service = new OAuthStateService(300);
        MockHttpSession session = new MockHttpSession();
        String state = service.createState(session);

        assertThat(service.consumeState(session, state)).isTrue();
        assertThat(service.consumeState(session, state)).isFalse();
    }
}
