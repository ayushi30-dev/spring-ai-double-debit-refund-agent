package com.bank.double_debit_refund_agent.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class BankTransaction {

    @Id
    private String txnId;
    private String customerId;
    private String merchantName;
    private BigDecimal amount;
    private LocalDate txnDate;
    private boolean refunded;

    public BankTransaction() {}

    public BankTransaction(String txnId, String customerId, String merchantName,
                           BigDecimal amount, LocalDate txnDate, boolean refunded) {
        this.txnId = txnId;
        this.customerId = customerId;
        this.merchantName = merchantName;
        this.amount = amount;
        this.txnDate = txnDate;
        this.refunded = refunded;
    }

    public String getTxnId() { return txnId; }
    public String getCustomerId() { return customerId; }
    public String getMerchantName() { return merchantName; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getTxnDate() { return txnDate; }
    public boolean isRefunded() { return refunded; }
    public void setRefunded(boolean refunded) { this.refunded = refunded; }
}