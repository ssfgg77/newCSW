package com.example.schwab.orders;

import com.example.schwab.api.SchwabApiClient;
import com.example.schwab.oauth.SchwabConnection;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class SchwabOrderService {

    private final SchwabApiClient apiClient;

    public SchwabOrderService(SchwabApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public ResponseEntity<String> listOrders(SchwabConnection connection, String accountId) {
        return apiClient.get("/accounts/" + accountId + "/orders", connection);
    }

    public ResponseEntity<String> previewOrder(
            SchwabConnection connection, String accountId, String body) {
        return apiClient.post("/accounts/" + accountId + "/previewOrder", connection, body);
    }

    public ResponseEntity<String> placeOrder(
            SchwabConnection connection, String accountId, String body) {
        return apiClient.post("/accounts/" + accountId + "/orders", connection, body);
    }
}
