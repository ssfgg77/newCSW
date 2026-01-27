package com.example.schwab.accounts;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SchwabAccountRepository extends JpaRepository<SchwabAccount, Long> {
    List<SchwabAccount> findByConnectionId(Long connectionId);
    Optional<SchwabAccount> findByConnectionIdAndSchwabAccountId(Long connectionId, String schwabAccountId);
}
