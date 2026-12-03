package com.bank.bank_demo.controller;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bank.bank_demo.service.transaction_service;

@RestController
@RequestMapping("/api/transactions")
public class api_transaction_controller {

    @Autowired
    transaction_service transaction_service;

    @GetMapping("/{transactionId}")
    public ResponseEntity<?> getTransaction(@PathVariable UUID transactionId) {
        return transaction_service.findTransactionById(transactionId)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Transaction not found"));
    }
}
