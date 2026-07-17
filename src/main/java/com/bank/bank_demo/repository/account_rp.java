package com.bank.bank_demo.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.bank.bank_demo.Model.Account;

@Repository
public interface account_rp extends JpaRepository<Account, UUID>{
    boolean existsByName(String name);
    
    boolean existsByEmail(String email);
}
