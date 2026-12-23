package com.miniloan.loan.application;

import com.miniloan.common.api.ResourceNotFoundException;
import com.miniloan.customer.application.CustomerLookup;
import com.miniloan.loan.domain.LoanApplication;
import com.miniloan.loan.persistence.LoanApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Locale;

@Service
public class LoanApplicationService {
    private final LoanApplicationRepository loanApplicationRepository;
    private final CustomerLookup customerLookup;

    public LoanApplicationService(LoanApplicationRepository loanApplicationRepository,
                                  CustomerLookup customerLookup) {
        this.loanApplicationRepository = loanApplicationRepository;
        this.customerLookup = customerLookup;
    }

    @Transactional
    public LoanApplication submit(Long customerId, BigDecimal requestedAmount, String currency, int termMonths) {
        if (!customerLookup.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer not found");
        }
        return loanApplicationRepository.save(new LoanApplication(customerId,
                requestedAmount, currency.toUpperCase(Locale.ROOT), termMonths));
    }

    @Transactional(readOnly = true)
    public LoanApplication getById(Long id) {
        return loanApplicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));
    }
}
