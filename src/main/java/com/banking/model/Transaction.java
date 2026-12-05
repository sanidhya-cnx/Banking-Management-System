package com.banking.model;

import java.math.BigDecimal;
import java.time.Instant;

public record Transaction(long id, long accountId, Long relatedAccountId,
                          Type type, BigDecimal amount, Instant createdAt) {
    public enum Type {
        DEPOSIT, WITHDRAWAL, TRANSFER_IN, TRANSFER_OUT
    }
}
