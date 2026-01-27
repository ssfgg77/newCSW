package com.example.schwab.accounts;

import com.example.schwab.auth.UserEntity;
import com.example.schwab.auth.UserService;
import com.example.schwab.oauth.SchwabConnection;
import com.example.schwab.oauth.SchwabConnectionRepository;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/schwab/accounts")
public class SchwabAccountController {

    private final UserService userService;
    private final SchwabConnectionRepository connectionRepository;
    private final SchwabAccountRepository accountRepository;
    private final SchwabAccountService accountService;

    public SchwabAccountController(
            UserService userService,
            SchwabConnectionRepository connectionRepository,
            SchwabAccountRepository accountRepository,
            SchwabAccountService accountService) {
        this.userService = userService;
        this.connectionRepository = connectionRepository;
        this.accountRepository = accountRepository;
        this.accountService = accountService;
    }

    @GetMapping
    public ResponseEntity<?> listAccounts() {
        Optional<UserEntity> user = currentUser();
        if (user.isEmpty()) {
            return ResponseEntity.status(401).build();
        }
        Optional<SchwabConnection> connection =
                connectionRepository.findByUserId(user.get().getId());
        if (connection.isEmpty()) {
            return ResponseEntity.status(404).body("No Schwab connection");
        }
        try {
            accountService.syncAccountNumbers(connection.get());
        } catch (Exception ex) {
            return ResponseEntity.status(502).body("Failed to sync accounts");
        }
        List<SchwabAccount> accounts =
                accountRepository.findByConnectionId(connection.get().getId());
        List<AccountSummary> summaries = accounts.stream()
                .map(a -> new AccountSummary(
                        a.getId(),
                        a.getSchwabAccountId(),
                        a.getDisplayAccountNumber(),
                        a.getNickname()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(summaries);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getAccount(@PathVariable Long id) {
        Optional<UserEntity> user = currentUser();
        if (user.isEmpty()) {
            return ResponseEntity.status(401).build();
        }
        Optional<SchwabConnection> connection =
                connectionRepository.findByUserId(user.get().getId());
        if (connection.isEmpty()) {
            return ResponseEntity.status(404).body("No Schwab connection");
        }
        Optional<SchwabAccount> account = accountRepository.findById(id);
        if (account.isEmpty()) {
            return ResponseEntity.status(404).body("Account not found");
        }
        if (!account.get().getConnectionId().equals(connection.get().getId())) {
            return ResponseEntity.status(404).body("Account not found");
        }
        return accountService.fetchAccount(connection.get(), account.get().getSchwabAccountId());
    }

    private Optional<UserEntity> currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return Optional.empty();
        }
        return userService.findByEmail(auth.getName());
    }

    public record AccountSummary(
            Long id,
            String schwabAccountId,
            String displayAccountNumber,
            String nickname) {}
}
