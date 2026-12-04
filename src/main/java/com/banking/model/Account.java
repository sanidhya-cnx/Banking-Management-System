package com.banking.model;

import java.math.BigDecimal;

public record Account(long id, Customer customer, BigDecimal balance) {
}
