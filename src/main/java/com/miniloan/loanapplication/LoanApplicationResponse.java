package com.miniloan.loanapplication;

import java.math.BigDecimal;
import java.time.Instant;

public record LoanApplicationResponse(Long id, Long customerId, BigDecimal requestedAmount, String currency,
                                      int termMonths, String status, Instant createdAt) {
    public static LoanApplicationResponse from(LoanApplication application) {
        return new LoanApplicationResponse(application.getId(), application.getCustomer().getId(),
                application.getRequestedAmount(), application.getCurrency(), application.getTermMonths(),
                application.getStatus(), application.getCreatedAt());
    }
}
