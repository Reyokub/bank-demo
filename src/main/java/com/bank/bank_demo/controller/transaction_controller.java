package com.bank.bank_demo.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bank.bank_demo.Model.Transaction;
import com.bank.bank_demo.service.transaction_service;

@RestController
@RequestMapping("/controller/transaction")
public class transaction_controller {
    @Autowired
    transaction_service transaction_service;

    @PutMapping("/putdeposit/{id}")
    public ResponseEntity<Transaction> putDepisot(@PathVariable UUID id, @RequestBody Map<String, Object> reqbody){
        Double amonut = Double.valueOf(reqbody.get("amount").toString());
        Transaction result = transaction_service.deposit(id, amonut);
        return ResponseEntity.ok(result);
    }
    
    @PutMapping("/putwithdraw/{id}")
    public ResponseEntity<Transaction> putWithdraw(@PathVariable UUID id, @RequestBody Map<String, Object> reqbody){
        Double amonut = Double.valueOf(reqbody.get("amount").toString());
        Transaction result = transaction_service.withdraw(id, amonut);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/getbalance")
    public ResponseEntity<Double> getBalance(@PathVariable UUID id){
        return ResponseEntity.ok(transaction_service.getBalance(id));
    }

    @GetMapping("/{id}/gethistory")
    public ResponseEntity<List<Transaction>> getHitory(@PathVariable UUID id){
        return ResponseEntity.ok(transaction_service.getHistory(id));
    }
}
