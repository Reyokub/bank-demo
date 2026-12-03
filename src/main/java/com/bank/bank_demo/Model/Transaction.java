package com.bank.bank_demo.Model;

import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name="transaction")
public class Transaction {
    @Id
    @GeneratedValue(generator = "uuid7")
    @Column(name = "transaction_id", updatable = false, nullable = false, columnDefinition = "BINARY(16)")
    private UUID transactionId;

    @ManyToOne(fetch= FetchType.LAZY)
    @JoinColumn(name= "accountId", nullable=false)
    @JsonIgnore
    private Account account;

    @NotBlank(message="กรุณากรอก Activity")
    @Column(name= "types", nullable=false)
    private String types;

    @NotNull(message="กรุณากรอกจำนวนเงิน")
    @Min(value=1, message="ยอดเงินต้องไม่ต่ำกว่า 0")
    @Column(name= "amount", nullable=false)
    private Double amount;

    @NotNull(message="ยอดเงินคงเหลือห้ามว่าง")
    @Column(name = "balanceAfter", nullable=false)
    private Double balanceAfter;

    @Column(name= "timestamp", nullable=false)
    private LocalDateTime timestamp;

    @JsonIgnore
    @Column(name = "account_sequence")
    private Long accountSequence;

    public Transaction(){}

    public UUID getTransactionId(){ return transactionId; }
    public void setTransactionId(UUID id) { this.transactionId = id; }

    public UUID getAccountId() { return account != null ? account.getAccountId() : null; }

    public Account getAccount(){ return account; }
    public void setAccount(Account accountId){ this.account = accountId; }

    public String getTypes(){ return types; }
    public void setTypes(String types){ this.types = types; }

    public Double getAmount(){ return amount; }
    public void setAmount(Double amount) { this.amount = amount; }

    public Double getBalanceAfter() { return balanceAfter; }
    public void setBalanceAfter(Double balanceAfter) { this.balanceAfter = balanceAfter; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public Long getAccountSequence() { return accountSequence; }
    public void setAccountSequence(Long accountSequence) { this.accountSequence = accountSequence; }

}
