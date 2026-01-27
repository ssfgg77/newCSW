package com.example.schwab.api;

import com.example.schwab.oauth.SchwabConnection;
import com.example.schwab.oauth.SchwabConnectionRepository;
import com.example.schwab.oauth.SchwabTokenService;
import com.example.schwab.oauth.TokenResponse;
import com.example.schwab.oauth.TokenRefreshException;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class SchwabApiClient {

    private final SchwabApiProperties apiProperties;
    private final SchwabTokenService tokenService;
    private final SchwabConnectionRepository connectionRepository;
    private final RestClient restClient;

    public SchwabApiClient(
            SchwabApiProperties apiProperties,
            SchwabTokenService tokenService,
            SchwabConnectionRepository connectionRepository) {
        this.apiProperties = apiProperties;
        this.tokenService = tokenService;
        this.connectionRepository = connectionRepository;
        this.restClient = RestClient.builder().baseUrl(apiProperties.getBaseUrl()).build();
    }

    public ResponseEntity<String> get(String path, SchwabConnection connection) {
        SchwabConnection refreshed = refreshIfExpired(connection);
        ResponseEntity<String> response = doGet(path, refreshed.getAccessTokenEnc());
        if (response.getStatusCode() == HttpStatus.UNAUTHORIZED) {
            if (refreshed.getRefreshTokenEnc() == null) {
                markReconnect(refreshed);
                return response;
            }
            try {
                TokenResponse tokenResponse = tokenService.refresh(refreshed.getRefreshTokenEnc());
                if (tokenResponse != null && tokenResponse.access_token() != null) {
                    refreshed = updateConnectionTokens(refreshed, tokenResponse);
                    response = doGet(path, refreshed.getAccessTokenEnc());
                }
            } catch (TokenRefreshException ex) {
                markReconnect(refreshed);
                return response;
            }
            if (response.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                markReconnect(refreshed);
            }
        }
        return response;
    }

    private SchwabConnection refreshIfExpired(SchwabConnection connection) {
        if (connection.getExpiresAt() == null || connection.getRefreshTokenEnc() == null) {
            if (connection.getRefreshTokenEnc() == null) {
                markReconnect(connection);
            }
            return connection;
        }
        if (connection.getExpiresAt().isAfter(Instant.now())) {
            return connection;
        }
        try {
            TokenResponse tokenResponse = tokenService.refresh(connection.getRefreshTokenEnc());
            if (tokenResponse == null || tokenResponse.access_token() == null) {
                markReconnect(connection);
                return connection;
            }
            return updateConnectionTokens(connection, tokenResponse);
        } catch (TokenRefreshException ex) {
            markReconnect(connection);
            return connection;
        }
    }

    private ResponseEntity<String> doGet(String path, String accessToken) {
        return restClient.get()
                .uri(path)
                .header("Authorization", "Bearer " + accessToken)
                .exchange((req, res) -> {
                    String body = null;
                    if (res.getBody() != null) {
                        body = new String(res.getBody().readAllBytes(), StandardCharsets.UTF_8);
                    }
                    return ResponseEntity.status(res.getStatusCode())
                            .headers(res.getHeaders())
                            .body(body);
                });
    }

    private SchwabConnection updateConnectionTokens(SchwabConnection connection, TokenResponse tokenResponse) {
        connection.setAccessTokenEnc(tokenResponse.access_token());
        if (tokenResponse.refresh_token() != null) {
            connection.setRefreshTokenEnc(tokenResponse.refresh_token());
        }
        if (tokenResponse.expires_in() != null) {
            connection.setExpiresAt(Instant.now().plusSeconds(tokenResponse.expires_in()));
        }
        connection.setUpdatedAt(Instant.now());
        return connectionRepository.save(connection);
    }

    private void markReconnect(SchwabConnection connection) {
        connection.setStatus("NEEDS_RECONNECT");
        connection.setUpdatedAt(Instant.now());
        connectionRepository.save(connection);
    }
}
