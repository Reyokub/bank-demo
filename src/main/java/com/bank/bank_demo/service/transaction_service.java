package com.bank.bank_demo.service;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.bank.bank_demo.DTO.TransactionHistoryDTO;
import com.bank.bank_demo.Model.Account;
import com.bank.bank_demo.Model.Transaction;
import com.bank.bank_demo.repository.account_rp;
import com.bank.bank_demo.repository.transaction_rp;

import jakarta.transaction.Transactional;

@Service
public class transaction_service {
    @Autowired
    transaction_rp transaction_rp;

    @Autowired
    account_rp account_rp;

    @Transactional
    public Transaction deposit(UUID accUuid, Double amount) {
        Account account = account_rp.findById(accUuid).orElseThrow();
        double newBalance = account.getBalanceAmount() + amount;
        account.setBalanceAmount(newBalance);
        account_rp.save(account);
        Long sequence = account_rp.allocateNextTransactionSequence(accUuid.toString());
        account = account_rp.findById(accUuid).orElseThrow();
        LocalDateTime transactionTime = LocalDateTime.now();
        account.setLastTransactionAt(transactionTime);
        Transaction txt = new Transaction();
        txt.setAccount(account);
        txt.setTypes("DEPOSIT");
        txt.setAmount(amount);
        txt.setBalanceAfter(newBalance);
        txt.setTimestamp(transactionTime);
        txt.setAccountSequence(sequence);

        return transaction_rp.save(txt);
    }

    @Transactional
    public Transaction withdraw(UUID accUuid, Double amount) {
        Account account = account_rp.findById(accUuid).orElseThrow();
        if (account.getBalanceAmount() < amount) {
            throw new IllegalArgumentException(
                    "ยอดเงินในบัญชีไม่เพียงพอ ยอดเงิน : " + account.getBalanceAmount() + "บาท");
        }
        double newBalance = account.getBalanceAmount() - amount;
        account.setBalanceAmount(newBalance);
        account_rp.save(account);
        Long sequence = account_rp.allocateNextTransactionSequence(accUuid.toString());
        account = account_rp.findById(accUuid).orElseThrow();
        LocalDateTime transactionTime = LocalDateTime.now();
        account.setLastTransactionAt(transactionTime);

        Transaction txt = new Transaction();
        txt.setAccount(account);
        txt.setTypes("WITHDRAW");
        txt.setAmount(amount);
        txt.setBalanceAfter(newBalance);
        txt.setTimestamp(transactionTime);
        txt.setAccountSequence(sequence);

        return transaction_rp.save(txt);
    }

    public Double getBalance(UUID accUuid) {
        Account account = account_rp.findById(accUuid)
                .orElseThrow(() -> new RuntimeException("Not Found Id" + accUuid));
        return account.getBalanceAmount();
    }

    public Optional<TransactionHistoryDTO> findTransactionById(UUID transactionId) {
        return transaction_rp.findById(transactionId).map(transaction -> new TransactionHistoryDTO(
                transaction.getTransactionId(),
                transaction.getAmount(),
                transaction.getBalanceAfter(),
                transaction.getTimestamp(),
                transaction.getTypes()));
    }

    public Page<TransactionHistoryDTO> getHistory(
            UUID accUuid,
            Pageable pageable) {
        long serviceStartNanos = System.nanoTime();

        long accountLookupStartNanos = System.nanoTime();
        Account account = account_rp.findById(accUuid)
                .orElseThrow(() -> new RuntimeException("Not Found Id " + accUuid));
        long accountLookupElapsedNanos = System.nanoTime() - accountLookupStartNanos;

        int limit = pageable.getPageSize();
        long total = account.getTransactionCount();
        PageWindow window = pageWindow(total, pageable);

        long historyQueryStartNanos = System.nanoTime();
        var content = window.fromEnd()
                ? transaction_rp.findLastTransactionHistoryDeferred(
                        accUuid.toString(), window.actualSize(), window.reverseOffset())
                : transaction_rp.findTransactionHistoryDeferred(
                        accUuid.toString(), limit, window.forwardOffset());
        long historyQueryElapsedNanos = System.nanoTime() - historyQueryStartNanos;
        long countQueryElapsedNanos = 0;
        Page<Transaction> transactions = new PageImpl<>(content, pageable, total);

        Page<TransactionHistoryDTO> result = transactions.map(t -> new TransactionHistoryDTO(
                t.getTransactionId(),
                t.getAmount(),
                t.getBalanceAfter(),
                t.getTimestamp(),
                t.getTypes()));
        long serviceElapsedNanos = System.nanoTime() - serviceStartNanos;

        System.out.printf("Performance gethistory repository.accountLookup: %.3f ms%n",
                accountLookupElapsedNanos / 1_000_000.0);
        System.out.printf("Performance gethistory repository.historyQuery: %.3f ms%n",
                historyQueryElapsedNanos / 1_000_000.0);
        System.out.printf("Performance gethistory repository.countQuery: %.3f ms%n",
                countQueryElapsedNanos / 1_000_000.0);
        System.out.printf("Performance gethistory service.total: %.3f ms%n",
                serviceElapsedNanos / 1_000_000.0);
        return result;
    }

    private PageWindow pageWindow(long totalElements, Pageable pageable) {
        long forwardOffset = pageable.getOffset();
        long remaining = Math.max(0L, totalElements - forwardOffset);
        int actualSize = (int) Math.min(pageable.getPageSize(), remaining);
        long reverseOffset = Math.max(0L, totalElements - forwardOffset - actualSize);
        boolean fromEnd = actualSize > 0 && reverseOffset < forwardOffset;
        return new PageWindow(forwardOffset, actualSize, reverseOffset, fromEnd);
    }

    private record PageWindow(long forwardOffset, int actualSize, long reverseOffset, boolean fromEnd) {}

}
