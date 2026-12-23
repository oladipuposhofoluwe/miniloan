package com.miniloan.loan.api;

import com.miniloan.loan.domain.LoanApplication;

import java.math.BigDecimal;
import java.time.Instant;

public record LoanApplicationResponse(Long id, Long customerId, BigDecimal requestedAmount, String currency,
                                      int termMonths, String status, Instant createdAt) {
    public static LoanApplicationResponse from(LoanApplication application) {
        return new LoanApplicationResponse(application.getId(), application.getCustomerId(),
                application.getRequestedAmount(), application.getCurrency(), application.getTermMonths(),
                application.getStatus(), application.getCreatedAt());
    }
}
