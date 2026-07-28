package com.contoso.banking.repository;

import com.contoso.banking.domain.BankTransaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BankTransactionRepository extends JpaRepository<BankTransaction, UUID> {
    List<BankTransaction> findByAccountIdOrderByCreatedAtDesc(Long accountId, Pageable pageable);
    boolean existsByReference(String reference);
}
