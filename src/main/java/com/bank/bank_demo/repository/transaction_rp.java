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

    // Deferred Join: ดึง ID จาก Index ก่อน แล้วค่อย JOIN เพื่อดึงข้อมูลเต็ม
    @Query(value = """
            SELECT t.*
            FROM `transaction` t
            INNER JOIN (
                SELECT transaction_id, `timestamp`
                FROM `transaction`
                WHERE account_id = UUID_TO_BIN(:accountId)
                ORDER BY `timestamp` DESC
                LIMIT :limit OFFSET :offset
            ) p ON t.transaction_id = p.transaction_id
            ORDER BY p.`timestamp` DESC
            """, nativeQuery = true)
    List<Transaction> findTransactionHistoryDeferred(
        @Param("accountId") String accountId,
        @Param("limit") int limit,
        @Param("offset") long offset
    );

    @Query(value = """
            SELECT COUNT(*)
            FROM `transaction`
            WHERE account_id = UUID_TO_BIN(:accountId)
            """, nativeQuery = true)
    long countTransactionHistoryByAccount(@Param("accountId") String accountId);

    // ประวัติธุรกรรมแบบกรองวันที่ (ยังใช้เมธอดเดิม)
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
