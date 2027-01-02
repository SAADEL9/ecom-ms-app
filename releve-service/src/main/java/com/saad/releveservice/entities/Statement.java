package com.saad.releveservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "statement", uniqueConstraints = @UniqueConstraint(
        name = "uk_statement_account_month", columnNames = {"account_id", "statement_month"}))
public class Statement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Column(name = "customer_id", nullable = false)
    private long customerId;

    @Column(name = "statement_month", nullable = false, length = 7)
    private String month;

    @Column(name = "opening_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal openingBalance;

    @Column(name = "closing_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal closingBalance;

    @Column(name = "total_credits", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalCredits;

    @Column(name = "total_debits", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalDebits;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public Statement() {
    }

    public Statement(String accountId, long customerId, String month, BigDecimal openingBalance,
                     BigDecimal closingBalance, BigDecimal totalCredits, BigDecimal totalDebits,
                     Instant createdAt) {
        this.accountId = accountId;
        this.customerId = customerId;
        this.month = month;
        this.openingBalance = openingBalance;
        this.closingBalance = closingBalance;
        this.totalCredits = totalCredits;
        this.totalDebits = totalDebits;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getAccountId() {
        return accountId;
    }

    public long getCustomerId() {
        return customerId;
    }

    public String getMonth() {
        return month;
    }

    public BigDecimal getOpeningBalance() {
        return openingBalance;
    }

    public BigDecimal getClosingBalance() {
        return closingBalance;
    }

    public BigDecimal getTotalCredits() {
        return totalCredits;
    }

    public BigDecimal getTotalDebits() {
        return totalDebits;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
