package com.example.schwab.api;

import com.example.schwab.oauth.SchwabConnection;
import com.example.schwab.oauth.SchwabConnectionRepository;
import com.example.schwab.oauth.SchwabTokenService;
import com.example.schwab.oauth.TokenRefreshException;
import com.example.schwab.oauth.TokenResponse;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SchwabApiClientReconnectTests {

    @Test
    void marksReconnectWhenRefreshTokenMissing() {
        SchwabApiProperties apiProperties = new SchwabApiProperties();
        apiProperties.setBaseUrl("https://api.test");
        SchwabTokenService tokenService = mock(SchwabTokenService.class);
        SchwabConnectionRepository connectionRepository = mock(SchwabConnectionRepository.class);
        when(connectionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        SchwabApiClient client = new SchwabApiClient(
                apiProperties,
                tokenService,
                connectionRepository,
                RestClient.builder(restTemplate));

        SchwabConnection connection = new SchwabConnection();
        connection.setStatus("CONNECTED");
        connection.setAccessTokenEnc("access");
        connection.setExpiresAt(Instant.now().plusSeconds(3600));

        server.expect(requestTo("https://api.test/resource"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer access"))
                .andRespond(withSuccess("ok", MediaType.TEXT_PLAIN));

        client.get("/resource", connection);

        assertThat(connection.getStatus()).isEqualTo("NEEDS_RECONNECT");
        verify(connectionRepository).save(connection);
        server.verify();
    }

    @Test
    void marksReconnectWhenRefreshFails() {
        SchwabApiProperties apiProperties = new SchwabApiProperties();
        apiProperties.setBaseUrl("https://api.test");
        SchwabTokenService tokenService = mock(SchwabTokenService.class);
        SchwabConnectionRepository connectionRepository = mock(SchwabConnectionRepository.class);
        when(connectionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        SchwabApiClient client = new SchwabApiClient(
                apiProperties,
                tokenService,
                connectionRepository,
                RestClient.builder(restTemplate));

        SchwabConnection connection = new SchwabConnection();
        connection.setStatus("CONNECTED");
        connection.setAccessTokenEnc("access");
        connection.setRefreshTokenEnc("refresh");
        connection.setExpiresAt(Instant.now().minusSeconds(10));

        when(tokenService.refresh("refresh"))
                .thenThrow(new TokenRefreshException("refresh failed", true, new RuntimeException("invalid_grant")));

        server.expect(requestTo("https://api.test/resource"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("ok", MediaType.TEXT_PLAIN));

        client.get("/resource", connection);

        assertThat(connection.getStatus()).isEqualTo("NEEDS_RECONNECT");
        verify(tokenService).refresh("refresh");
        verify(connectionRepository).save(connection);
        server.verify();
    }

    @Test
    void marksReconnectAfterUnauthorizedRetry() {
        SchwabApiProperties apiProperties = new SchwabApiProperties();
        apiProperties.setBaseUrl("https://api.test");
        SchwabTokenService tokenService = mock(SchwabTokenService.class);
        SchwabConnectionRepository connectionRepository = mock(SchwabConnectionRepository.class);
        when(connectionRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        RestTemplate restTemplate = new RestTemplate();
        MockRestServiceServer server = MockRestServiceServer.createServer(restTemplate);
        SchwabApiClient client = new SchwabApiClient(
                apiProperties,
                tokenService,
                connectionRepository,
                RestClient.builder(restTemplate));

        SchwabConnection connection = new SchwabConnection();
        connection.setStatus("CONNECTED");
        connection.setAccessTokenEnc("access");
        connection.setRefreshTokenEnc("refresh");
        connection.setExpiresAt(Instant.now().plusSeconds(3600));

        when(tokenService.refresh("refresh"))
                .thenReturn(new TokenResponse("new-access", "new-refresh", 3600, null, null));

        server.expect(requestTo("https://api.test/resource"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer access"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));
        server.expect(requestTo("https://api.test/resource"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer new-access"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        var response = client.get("/resource", connection);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(connection.getStatus()).isEqualTo("NEEDS_RECONNECT");
        verify(tokenService).refresh("refresh");
        verify(connectionRepository, atLeastOnce()).save(connection);
        server.verify();
    }
}
