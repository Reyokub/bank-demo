package com.bank.bank_demo.controller;

import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bank.bank_demo.DTO.TransactionHistoryDTO;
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
    public ResponseEntity<Page<TransactionHistoryDTO>> getHistory(
            @PathVariable UUID id,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size
            ) {
                if ((month == null) != (year == null)) {
                    throw new IllegalArgumentException("month and year must be provided together");
                }
                if (month != null && (month < 1 || month > 12)) {
                    throw new IllegalArgumentException("month must be between 1 and 12");
                }
                if (year != null && year < 1) {
                    throw new IllegalArgumentException("year must be a positive AD year");
                }
                if (page < 0) {
                    throw new IllegalArgumentException("page must not be negative");
                }
                if (size < 1 || size > 25) {
                    throw new IllegalArgumentException("size must be between 1 and 25");
                }
                Pageable pageable = PageRequest.of(
                    page,
                    size
                );
                long serviceStartTime = System.nanoTime();
                Page<TransactionHistoryDTO> history = transaction_service.getHistory(id, pageable, month, year);
                long serviceElapsedNanos = System.nanoTime() - serviceStartTime;

                System.out.println("Get Transaction History Debug - Account ID: " + id);
                System.out.println("Get Transaction History Debug - Request page: " + page + ", size: " + size);
                System.out.println("Get Transaction History Debug - pageSize: " + size);
                System.out.println("Get Transaction History Debug - Records: " + history.getNumberOfElements());
                System.out.println("Get Transaction History Debug - totalElements: " + history.getTotalElements());
                System.out.println("Get Transaction History Debug - totalPages: " + history.getTotalPages());
                System.out.println("Get Transaction History Debug - Service time (ns): " + serviceElapsedNanos);

                return ResponseEntity.ok(history);
    }
}
