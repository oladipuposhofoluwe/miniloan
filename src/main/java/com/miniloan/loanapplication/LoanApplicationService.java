package com.miniloan.loanapplication;

import com.miniloan.common.api.ResourceNotFoundException;
import com.miniloan.customer.Customer;
import com.miniloan.customer.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class LoanApplicationService {
    private final LoanApplicationRepository loanApplicationRepository;
    private final CustomerRepository customerRepository;

    public LoanApplicationService(LoanApplicationRepository loanApplicationRepository,
                                  CustomerRepository customerRepository) {
        this.loanApplicationRepository = loanApplicationRepository;
        this.customerRepository = customerRepository;
    }

    @Transactional
    public LoanApplicationResponse submit(Long customerId, SubmitLoanApplicationRequest request) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
        LoanApplication application = loanApplicationRepository.save(new LoanApplication(customer,
                request.requestedAmount(), request.currency().toUpperCase(Locale.ROOT), request.termMonths()));
        return LoanApplicationResponse.from(application);
    }

    @Transactional(readOnly = true)
    public LoanApplicationResponse getById(Long id) {
        return loanApplicationRepository.findById(id)
                .map(LoanApplicationResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Loan application not found"));
    }
}
