package com.bank.bank_demo.service;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import com.bank.bank_demo.Model.Account;
import com.bank.bank_demo.repository.account_rp;
import com.bank.bank_demo.repository.transaction_rp;

import jakarta.transaction.Transactional;

@Service
public class account_service {
    @Autowired
    account_rp account_rp;

    @Autowired
    transaction_rp transaction_rp;
    public Account createAccount(Account account){
        if(account_rp.existsByName(account.getName())){
            throw new IllegalArgumentException("ชื่อผู้ใช้ มีอยู่ในระบบแล้ว");
        }
        
        if(account_rp.existsByEmail(account.getEmail())){
            throw new IllegalArgumentException("อีเมล มีอยู่ในระบบแล้ว");
        }
        return account_rp.save(account);
    }
    public List<Account> getAllAccount(){
        return account_rp.findAll();
    }
    public List<Account> getFiveAccountsWithLatestTransactions(){
        return transaction_rp.findAccountsByLatestTransaction(PageRequest.of(0, 5));
    }
    public Account getAccountId(UUID id){
        return account_rp.findById(id).orElseThrow();
    }
    public Account updateAccount(UUID id, Account account){
        Account oldAccount = getAccountId(id);
        oldAccount.setName(account.getName());
        oldAccount.setEmail(account.getEmail());
        oldAccount.setPhone(account.getPhone());

        return account_rp.save(oldAccount);
    }
    @Transactional
    public void deleteAccount(UUID id){
        Account accountDel = getAccountId(id);

        if(accountDel.getBalanceAmount() > 0){
            throw new IllegalArgumentException("ไม่สามารถลบบัญชีได้ ยังมีเงินเหลืออยู่: " 
                                            + accountDel.getBalanceAmount() + " บาท ต้องถอนเงินให้เหลือ 0 ");
        }
        transaction_rp.deleteByAccountId(id);
        account_rp.delete(accountDel);
    }
}
