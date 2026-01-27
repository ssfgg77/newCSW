package com.example.schwab.accounts;

import com.example.schwab.api.SchwabApiClient;
import com.example.schwab.oauth.SchwabConnection;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Iterator;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

@Service
public class SchwabAccountService {

    private final SchwabApiClient apiClient;
    private final SchwabAccountRepository accountRepository;
    private final ObjectMapper objectMapper;

    public SchwabAccountService(
            SchwabApiClient apiClient,
            SchwabAccountRepository accountRepository,
            ObjectMapper objectMapper) {
        this.apiClient = apiClient;
        this.accountRepository = accountRepository;
        this.objectMapper = objectMapper;
    }

    public void syncAccountNumbers(SchwabConnection connection) throws Exception {
        ResponseEntity<String> response = apiClient.get("/accounts/accountNumbers", connection);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new IllegalStateException("Failed to fetch account numbers");
        }
        JsonNode node = objectMapper.readTree(response.getBody());
        if (!node.isArray()) {
            return;
        }
        Iterator<JsonNode> elements = node.elements();
        while (elements.hasNext()) {
            JsonNode item = elements.next();
            String hashValue = textOrNull(item, "hashValue");
            String accountNumber = textOrNull(item, "accountNumber");
            if (hashValue == null && accountNumber == null) {
                continue;
            }
            String accountId = hashValue != null ? hashValue : accountNumber;
            SchwabAccount account = accountRepository
                    .findByConnectionIdAndSchwabAccountId(connection.getId(), accountId)
                    .orElseGet(SchwabAccount::new);
            account.setConnectionId(connection.getId());
            account.setSchwabAccountId(accountId);
            account.setDisplayAccountNumber(accountNumber);
            if (account.getCreatedAt() == null) {
                account.setCreatedAt(Instant.now());
            }
            accountRepository.save(account);
        }
    }

    public ResponseEntity<String> fetchAccounts(SchwabConnection connection) {
        return apiClient.get("/accounts", connection);
    }

    public ResponseEntity<String> fetchAccount(SchwabConnection connection, String accountId) {
        return apiClient.get("/accounts/" + accountId, connection);
    }

    private String textOrNull(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && !value.isNull() ? value.asText() : null;
    }
}
