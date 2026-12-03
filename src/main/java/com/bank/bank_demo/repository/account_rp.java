package com.bank.bank_demo.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.bank.bank_demo.Model.Account;

@Repository
public interface account_rp extends JpaRepository<Account, UUID>{
    @Query("SELECT a FROM Account a WHERE a.lastTransactionAt IS NOT NULL ORDER BY a.lastTransactionAt DESC")
    List<Account> findRecentTransactionAccounts(Pageable pageable);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE account_profile SET transaction_count = LAST_INSERT_ID(transaction_count + 1) WHERE transaction_id = UUID_TO_BIN(:accountId)", nativeQuery = true)
    int advanceTransactionSequence(@Param("accountId") String accountId);

    @Query(value = "SELECT LAST_INSERT_ID()", nativeQuery = true)
    Long getAllocatedTransactionSequence();

    default Long allocateNextTransactionSequence(String accountId) {
        if (advanceTransactionSequence(accountId) != 1) {
            throw new IllegalStateException("Account not found while allocating transaction sequence");
        }
        return getAllocatedTransactionSequence();
    }

    boolean existsByName(String name);
    
    boolean existsByEmail(String email);
}
