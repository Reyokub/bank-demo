package com.bank.bank_demo.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bank.bank_demo.Model.Account;
import com.bank.bank_demo.service.account_service;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/controller/accounts")
public class account_controller {
    @Autowired
    account_service account_service;

    @PostMapping("/create")
    public ResponseEntity<Account> create_account(@Valid @RequestBody Account account){
        Account create = account_service.createAccount(account);
        return ResponseEntity.ok(create);
    }
    
    @GetMapping("/getUserAll")
    public ResponseEntity<List<Account>> getAllAccounts() {
        return ResponseEntity.ok(account_service.getAllAccount());
    }

    @GetMapping("/getRecentTransactionAccounts")
    public ResponseEntity<List<Account>> getRecentTransactionAccounts() {
        return ResponseEntity.ok(account_service.getFiveAccountsWithLatestTransactions());
    }

    @GetMapping("getUserId/{id}")
    public ResponseEntity<Account> getAccountId(@PathVariable UUID id){
        return ResponseEntity.ok(account_service.getAccountId(id));
    }

    @PutMapping("updateUser/{id}")
    public ResponseEntity<Account> updateAccount(@PathVariable UUID id, @RequestBody Account account){
        Account acc_update = account_service.updateAccount(id, account);
        return ResponseEntity.ok(acc_update);
    }

    @DeleteMapping("deleteUser/{id}")
    public ResponseEntity<String> deleteAccount(@PathVariable UUID id){
        account_service.deleteAccount(id);
        return ResponseEntity.ok("ลบบัญชีสำเร็จแล้ว!");
    }
}
