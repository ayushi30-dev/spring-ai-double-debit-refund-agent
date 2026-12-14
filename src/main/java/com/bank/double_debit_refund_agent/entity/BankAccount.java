package com.bank.double_debit_refund_agent.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;

@Entity
public class BankAccount {

    @Id
    private String customerId;
    private String customerName;
    private BigDecimal balance;

    public BankAccount() {}

    public BankAccount(String customerId, String customerName, BigDecimal balance) {
        this.customerId = customerId;
        this.customerName = customerName;
        this.balance = balance;
    }

    public String getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
}