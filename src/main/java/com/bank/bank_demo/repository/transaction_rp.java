package com.bank.bank_demo.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bank.bank_demo.Model.Transaction;

@Repository
public interface transaction_rp extends JpaRepository<Transaction, UUID> {}
