package com.miniloan.loanapplication;

import com.miniloan.customer.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "loan_applications")
public class LoanApplication {
    public static final String SUBMITTED = "SUBMITTED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "requested_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal requestedAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "term_months", nullable = false)
    private int termMonths;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected LoanApplication() {}

    public LoanApplication(Customer customer, BigDecimal requestedAmount, String currency, int termMonths) {
        this.customer = customer;
        this.requestedAmount = requestedAmount;
        this.currency = currency;
        this.termMonths = termMonths;
        this.status = SUBMITTED;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Customer getCustomer() { return customer; }
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public String getCurrency() { return currency; }
    public int getTermMonths() { return termMonths; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
