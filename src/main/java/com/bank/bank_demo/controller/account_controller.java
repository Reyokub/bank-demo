package com.bank.bank_demo.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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

    @PostMapping
    public ResponseEntity<Account> create_account(@Valid @RequestBody Account account){
        Account create = account_service.createAccount(account);
        return ResponseEntity.ok(create);
    }
    
    @GetMapping
    public ResponseEntity<List<Account>> getAllAccounts() {
        return ResponseEntity.ok(account_service.getAllAccount());
    }
}
