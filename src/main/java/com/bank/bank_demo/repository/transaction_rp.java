package com.bank.bank_demo.repository;

import java.time.LocalDateTime;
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

    @Query(value = """
            SELECT t.*
            FROM `transaction` t
            INNER JOIN (
                SELECT transaction_id, `timestamp`
                FROM `transaction`
                WHERE account_id = UUID_TO_BIN(:accountId)
                ORDER BY `timestamp` DESC, transaction_id DESC
                LIMIT :limit OFFSET :offset
            ) p ON t.transaction_id = p.transaction_id
            ORDER BY p.`timestamp` DESC, p.transaction_id DESC
            """, nativeQuery = true)
    List<Transaction> findTransactionHistoryDeferred(
        @Param("accountId") String accountId,
        @Param("limit") int limit,
        @Param("offset") long offset
    );

    @Query(value = """
            SELECT t.*
            FROM `transaction` t
            INNER JOIN (
                SELECT transaction_id, `timestamp`
                FROM `transaction`
                WHERE account_id = UUID_TO_BIN(:accountId)
                ORDER BY `timestamp` ASC, transaction_id ASC
                LIMIT :limit OFFSET :reverseOffset
            ) p ON t.transaction_id = p.transaction_id
            ORDER BY p.`timestamp` DESC, p.transaction_id DESC
            """, nativeQuery = true)
    List<Transaction> findLastTransactionHistoryDeferred(
        @Param("accountId") String accountId,
        @Param("limit") int limit,
        @Param("reverseOffset") long reverseOffset
    );

    @Query(value = """
            SELECT t.*
            FROM `transaction` t
            INNER JOIN (
                SELECT transaction_id, `timestamp`
                FROM `transaction`
                WHERE account_id = UUID_TO_BIN(:accountId)
                  AND `timestamp` >= :startDate
                  AND `timestamp` < :endDate
                ORDER BY `timestamp` DESC, transaction_id DESC
                LIMIT :limit OFFSET :offset
            ) p ON t.transaction_id = p.transaction_id
            ORDER BY p.`timestamp` DESC, p.transaction_id DESC
            """, nativeQuery = true)
    List<Transaction> findTransactionHistoryDeferredByDate(
        @Param("accountId") String accountId,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        @Param("limit") int limit,
        @Param("offset") long offset
    );

    @Query(value = """
            SELECT t.*
            FROM `transaction` t
            INNER JOIN (
                SELECT transaction_id, `timestamp`
                FROM `transaction`
                WHERE account_id = UUID_TO_BIN(:accountId)
                  AND `timestamp` >= :startDate
                  AND `timestamp` < :endDate
                ORDER BY `timestamp` ASC, transaction_id ASC
                LIMIT :limit OFFSET :reverseOffset
            ) p ON t.transaction_id = p.transaction_id
            ORDER BY p.`timestamp` DESC, p.transaction_id DESC
            """, nativeQuery = true)
    List<Transaction> findLastTransactionHistoryDeferredByDate(
        @Param("accountId") String accountId,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate,
        @Param("limit") int limit,
        @Param("reverseOffset") long reverseOffset
    );

    @Query(value = """
            SELECT COUNT(*)
            FROM `transaction`
            WHERE account_id = UUID_TO_BIN(:accountId)
            """, nativeQuery = true)
    long countTransactionHistoryByAccount(@Param("accountId") String accountId);

    @Query(value = """
            SELECT COUNT(*)
            FROM `transaction`
            WHERE account_id = UUID_TO_BIN(:accountId)
              AND `timestamp` >= :startDate
              AND `timestamp` < :endDate
            """, nativeQuery = true)
    long countTransactionHistoryByAccountAndDate(
        @Param("accountId") String accountId,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );

    @Modifying
    @Query("DELETE FROM Transaction t WHERE t.account.accountId = :accountId")
    void deleteByAccountId(@Param("accountId") UUID accountId);
}
