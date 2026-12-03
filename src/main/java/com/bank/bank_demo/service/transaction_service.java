package com.bank.bank_demo.service;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.UUID;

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
        Transaction txt = new Transaction();
        txt.setAccount(account);
        txt.setTypes("DEPOSIT");
        txt.setAmount(amount);
        txt.setBalanceAfter(newBalance);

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

        Transaction txt = new Transaction();
        txt.setAccount(account);
        txt.setTypes("WITHDRAW");
        txt.setAmount(amount);
        txt.setBalanceAfter(newBalance);

        return transaction_rp.save(txt);
    }

    public Double getBalance(UUID accUuid) {
        Account account = account_rp.findById(accUuid)
                .orElseThrow(() -> new RuntimeException("Not Found Id" + accUuid));
        return account.getBalanceAmount();
    }

    public Page<TransactionHistoryDTO> getHistory(
            UUID accUuid,
            Pageable pageable) {
        return getHistory(accUuid, pageable, null, null);
    }

    public Page<TransactionHistoryDTO> getHistory(
            UUID accUuid,
            Pageable pageable,
            Integer month,
            Integer year) {
        if ((month == null) != (year == null)) {
            throw new IllegalArgumentException("month and year must be provided together");
        }

        account_rp.findById(accUuid)
                .orElseThrow(() -> new RuntimeException("Not Found Id " + accUuid));

        Page<Transaction> transactions;

        if (month == null) {
            long offset = pageable.getOffset();
            int limit = pageable.getPageSize();

            var content = transaction_rp.findTransactionHistoryDeferred(
                    accUuid.toString(),
                    limit,
                    offset);
            long total = transaction_rp.countTransactionHistoryByAccount(accUuid.toString());
            transactions = new PageImpl<>(content, pageable, total);

        } else {
            YearMonth selectedMonth = YearMonth.of(year, month);
            LocalDateTime startDate = selectedMonth.atDay(1).atStartOfDay();
            LocalDateTime endDate = selectedMonth.plusMonths(1).atDay(1).atStartOfDay();

            transactions = transaction_rp
                    .findByAccount_AccountIdAndTimestampGreaterThanEqualAndTimestampLessThanOrderByTimestampDesc(
                            accUuid, startDate, endDate, pageable);
        }

        return transactions.map(t -> new TransactionHistoryDTO(
                t.getTransactionId(),
                t.getAmount(),
                t.getBalanceAfter(),
                t.getTimestamp(),
                t.getTypes()));
    }

}
