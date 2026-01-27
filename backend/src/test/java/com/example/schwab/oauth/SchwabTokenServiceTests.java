package com.example.schwab.oauth;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SchwabTokenServiceTests {

    @Test
    void refreshUsesRefreshCodeGrant() {
        SchwabOAuthProperties properties = new SchwabOAuthProperties();
        properties.setTokenUrl("https://auth.schwab.com/oauth/token");

        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        SchwabTokenService service = new SchwabTokenService(properties, RestClient.builder(restTemplate));

        server.expect(requestTo(properties.getTokenUrl()))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_FORM_URLENCODED))
                .andExpect(content().formDataContains(Map.of(
                        "grant_type", "refresh_code",
                        "refresh_code", "refresh-token")))
                .andRespond(withSuccess("""
                        {"access_token":"new-access","refresh_token":"new-refresh","expires_in":3600}
                        """, MediaType.APPLICATION_JSON));

        TokenResponse response = service.refresh("refresh-token");

        assertThat(response.access_token()).isEqualTo("new-access");
        server.verify();
    }
}
