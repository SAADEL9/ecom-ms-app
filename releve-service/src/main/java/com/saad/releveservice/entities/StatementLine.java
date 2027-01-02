package com.saad.releveservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "statement_line", uniqueConstraints = @UniqueConstraint(
        name = "uk_statement_line_operation", columnNames = {"statement_id", "operation_id"}))
public class StatementLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "statement_id", nullable = false)
    private Statement statement;

    @Column(name = "operation_id", nullable = false)
    private long operationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OperationType type;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "operation_date", nullable = false)
    private Instant operationDate;

    public StatementLine() {
    }

    public StatementLine(Statement statement, long operationId, OperationType type,
                         BigDecimal amount, Instant operationDate) {
        this.statement = statement;
        this.operationId = operationId;
        this.type = type;
        this.amount = amount;
        this.operationDate = operationDate;
    }

    public Long getId() {
        return id;
    }

    public Statement getStatement() {
        return statement;
    }

    public long getOperationId() {
        return operationId;
    }

    public OperationType getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Instant getOperationDate() {
        return operationDate;
    }
}
