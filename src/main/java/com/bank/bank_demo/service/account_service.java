package com.bank.bank_demo.service;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.bank.bank_demo.Model.Account;
import com.bank.bank_demo.repository.account_rp;

@Service
public class account_service {
    @Autowired
    account_rp account_rp;

    public Account createAccount(Account account){
        return account_rp.save(account);
    }
    public List<Account> getAllAccount(){
        return account_rp.findAll();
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
    public void deleteAccount(UUID id){
        Account accountDel = getAccountId(id);

        if(accountDel.getBalanceAmount() > 0){
            throw new IllegalStateException("ไม่สามารถลบบัญชีได้ ยังมีเงินเหลืออยู่: " 
                                            + accountDel.getBalanceAmount() + " บาท ต้องถอนเงินให้เหลือ 0 ");
        }
        account_rp.delete(accountDel);
    }
}
