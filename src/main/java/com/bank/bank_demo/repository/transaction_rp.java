package com.bank.bank_demo.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.bank.bank_demo.Model.Transaction;

@Repository
public interface transaction_rp extends JpaRepository<Transaction, UUID> {
    List<Transaction> findByAccount_AccountIdOrderByTimestampAsc(UUID accountId);
    @Modifying
    @Query("DELETE FROM Transaction t WHERE t.account.accountId = :accountId")
    void deleteByAccountId(@Param("accountId") UUID accountId);
}
