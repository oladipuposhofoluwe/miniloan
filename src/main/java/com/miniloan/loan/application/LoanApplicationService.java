package com.miniloan.loan.application;

import com.miniloan.common.api.InvalidRequestException;
import com.miniloan.common.api.ResourceNotFoundException;
import com.miniloan.customer.application.CustomerProfileLookup;
import com.miniloan.loan.domain.LoanApplication;
import com.miniloan.loan.persistence.LoanApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

@Service
public class LoanApplicationService {
    private final LoanApplicationRepository loanApplicationRepository;
    private final CustomerProfileLookup customerProfileLookup;

    public LoanApplicationService(LoanApplicationRepository loanApplicationRepository,
                                  CustomerProfileLookup customerProfileLookup) {
        this.loanApplicationRepository = loanApplicationRepository;
        this.customerProfileLookup = customerProfileLookup;
    }

    @Transactional
    public LoanApplication submit(UUID targetUserId, BigDecimal requestedAmount, String currency, int termMonths,
                                  UUID callerUserId, boolean admin) {
        UUID profileUserId;
        if (admin) {
            if (targetUserId == null) {
                throw new InvalidRequestException("targetUserId", "targetUserId is required for ADMIN submissions");
            }
            profileUserId = targetUserId;
        } else {
            if (targetUserId != null) {
                throw new InvalidRequestException("targetUserId", "Customers must not specify targetUserId");
            }
            profileUserId = callerUserId;
        }

        Long customerId = customerProfileLookup.findCustomerIdByUserId(profileUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        return loanApplicationRepository.save(new LoanApplication(customerId,
                requestedAmount, currency.toUpperCase(Locale.ROOT), termMonths));
    }

    @Transactional(readOnly = true)
    public LoanApplication getById(Long id, Long callerCustomerId, boolean admin) {
        if (admin) {
            return loanApplicationRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));
        }
        return loanApplicationRepository.findByIdAndCustomerId(id, callerCustomerId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));
    }
}
