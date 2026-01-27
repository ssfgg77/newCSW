package com.example.schwab.integration;

import com.example.schwab.api.SchwabApiClient;
import com.example.schwab.api.SchwabApiProperties;
import com.example.schwab.auth.UserService;
import com.example.schwab.oauth.OAuthController;
import com.example.schwab.oauth.OAuthStateService;
import com.example.schwab.oauth.SchwabConnection;
import com.example.schwab.oauth.SchwabConnectionRepository;
import com.example.schwab.oauth.SchwabOAuthProperties;
import com.example.schwab.oauth.SchwabTokenService;
import java.net.URI;
import java.time.Instant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.client.RestClient;
import com.github.tomakehurst.wiremock.WireMockServer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

class SchwabWireMockIntegrationTests {

    private WireMockServer wireMock;

    @BeforeEach
    void startWireMock() {
        wireMock = new WireMockServer(options().dynamicPort());
        wireMock.start();
    }

    @AfterEach
    void stopWireMock() {
        if (wireMock != null) {
            wireMock.stop();
        }
    }

    @Test
    void connectRedirectsToWireMockLocation() {
        wireMock.stubFor(get(urlPathEqualTo("/oauth/authorize"))
                .willReturn(aResponse()
                        .withStatus(302)
                        .withHeader("Location", wireMock.baseUrl() + "/lms")));

        SchwabOAuthProperties properties = new SchwabOAuthProperties();
        properties.setAuthorizeUrl(wireMock.baseUrl() + "/oauth/authorize");
        properties.setTokenUrl(wireMock.baseUrl() + "/oauth/token");
        properties.setRedirectUri("https://local.example/callback");
        properties.setClientId("client123");
        properties.setClientSecret("secret");
        properties.setScopes("trade");

        OAuthController controller = new OAuthController(
                properties,
                new OAuthStateService(300),
                mock(UserService.class),
                mock(SchwabConnectionRepository.class),
                RestClient.builder());

        var response = controller.connect(new MockHttpServletRequest());

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FOUND);
        assertThat(response.getHeaders().getLocation())
                .isEqualTo(URI.create(wireMock.baseUrl() + "/lms"));
    }

    @Test
    void apiClientCallsWireMockBaseUrl() {
        wireMock.stubFor(get(urlEqualTo("/resource"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("ok")));

        SchwabApiProperties apiProperties = new SchwabApiProperties();
        apiProperties.setBaseUrl(wireMock.baseUrl());
        SchwabApiClient client = new SchwabApiClient(
                apiProperties,
                mock(SchwabTokenService.class),
                mock(SchwabConnectionRepository.class),
                RestClient.builder());

        SchwabConnection connection = new SchwabConnection();
        connection.setStatus("CONNECTED");
        connection.setAccessTokenEnc("access-token");
        connection.setRefreshTokenEnc("refresh-token");
        connection.setExpiresAt(Instant.now().plusSeconds(3600));

        var response = client.get("/resource", connection);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isEqualTo("ok");
        verify(getRequestedFor(urlEqualTo("/resource"))
                .withHeader("Authorization", equalTo("Bearer access-token")));
    }
}
