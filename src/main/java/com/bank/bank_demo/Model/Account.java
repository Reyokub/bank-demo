package com.bank.bank_demo.Model;


import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "account_profile")
public class Account{

    @Id
    @GeneratedValue(generator = "uuid7")
    @Column(name = "transaction_id", updatable = false, nullable = false, columnDefinition = "BINARY(16)")
    private UUID accountId;

    @NotBlank(message = "กรุณากรอกชื่อบัญชี ห้ามว่าง")
    @Column(name = "account_name", nullable=false)
    private String name;

    @NotBlank(message = "กรุณากรอกอีเมล ห้ามว่าง")
    @Column(name = "account_email", nullable=false)
    private String email;

    @NotBlank(message = "กรุณากรอกเบอร์โทรศัพท์ ห้ามว่าง")
    @Column(name = "account_phone", nullable=false)
    private String phone;

    @NotNull(message= "ยอดเงิน ห้ามว่าง")
    @Min(value = 0, message= "ยอดเงินต้องไม่ต่ำกว่า 0 บาท")
    @Column(name= "balance", nullable=false)
    private Double balanceAmount = 0.0;

    @JsonIgnore
    @Column(name = "last_transaction_at")
    private LocalDateTime lastTransactionAt;

    @JsonIgnore
    @Column(name = "transaction_count", nullable = false)
    private long transactionCount;

    @CreationTimestamp
    @Column(name= "createAt", nullable=false)
    private LocalDateTime createAt;
    
    public Account() {}

    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Double getBalanceAmount() { return balanceAmount; }
    public void setBalanceAmount(Double balanceAmount) { this.balanceAmount = balanceAmount; }

    public LocalDateTime getLastTransactionAt() { return lastTransactionAt; }
    public void setLastTransactionAt(LocalDateTime lastTransactionAt) { this.lastTransactionAt = lastTransactionAt; }

    public long getTransactionCount() { return transactionCount; }
    public void setTransactionCount(long transactionCount) { this.transactionCount = transactionCount; }

    public LocalDateTime getCreatedAt() { return createAt; }
    public void setCreatedAt(LocalDateTime createAt) { this.createAt = createAt; }
}
