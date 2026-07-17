package com.bank.bank_demo.service;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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
    public Transaction deposit(UUID accUuid, Double amount){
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
    public Transaction withdraw(UUID accUuid, Double amount){
        Account account = account_rp.findById(accUuid).orElseThrow();
        if(account.getBalanceAmount() < amount){
            throw new IllegalArgumentException("ยอดเงินในบัญชีไม่เพียงพอ ยอดเงิน : " + account.getBalanceAmount() + "บาท");
        }
        double newBalance= account.getBalanceAmount() - amount;
        account.setBalanceAmount(newBalance);
        account_rp.save(account);

        Transaction txt = new Transaction();
        txt.setAccount(account);
        txt.setTypes("WITHDRAW");
        txt.setAmount(amount);
        txt.setBalanceAfter(newBalance);

        return transaction_rp.save(txt);
    }
    public Double getBalance(UUID accUuid){
        Account account = account_rp.findById(accUuid)
            .orElseThrow(() -> new RuntimeException("Not Found Id" + accUuid));
        return account.getBalanceAmount();
    }
    public List<Transaction> getHistory(UUID accUuid){
        account_rp.findById(accUuid)
            .orElseThrow(() -> new RuntimeException("Not Found Id" + accUuid));
        return transaction_rp.findByAccount_AccountIdOrderByTimestampAsc(accUuid);
    }
}
