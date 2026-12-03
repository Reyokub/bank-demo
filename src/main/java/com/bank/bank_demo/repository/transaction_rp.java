package com.bank.bank_demo.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.bank.bank_demo.Model.Account;
import com.bank.bank_demo.Model.Transaction;

@Repository
public interface transaction_rp extends JpaRepository<Transaction, UUID> {
    @Query("SELECT t.account FROM Transaction t GROUP BY t.account ORDER BY MAX(t.timestamp) DESC")
    List<Account> findAccountsByLatestTransaction(Pageable pageable);

    Page<Transaction> findByAccount_AccountIdOrderByTimestampDesc(
        UUID accountId,
        Pageable pageable
    );
    Page<Transaction> findByAccount_AccountIdAndTimestampGreaterThanEqualAndTimestampLessThanOrderByTimestampDesc(
        UUID accountId,
        LocalDateTime startDate,
        LocalDateTime endDate,
        Pageable pageable
    );
    @Modifying
    @Query("DELETE FROM Transaction t WHERE t.account.accountId = :accountId")
    void deleteByAccountId(@Param("accountId") UUID accountId);
}
