package com.bank.bank_demo.DTO;

import java.time.LocalDateTime;
import java.util.UUID;

public record TransactionHistoryDTO(
    UUID transactionId,
    Double amount,
    Double balanceAfter,
    LocalDateTime timestamp,
    String types
) {}