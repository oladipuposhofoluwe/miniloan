package com.miniloan.loan.api;

import com.miniloan.loan.application.LoanApplicationService;
import com.miniloan.loan.domain.LoanApplication;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/loan-applications")
public class LoanApplicationController {
    private final LoanApplicationService loanApplicationService;

    public LoanApplicationController(LoanApplicationService loanApplicationService) {
        this.loanApplicationService = loanApplicationService;
    }

    @PostMapping("/customers/{customerId}")
    @ResponseStatus(HttpStatus.CREATED)
    public LoanApplicationResponse submit(@PathVariable @Positive Long customerId,
                                          @Valid @RequestBody SubmitLoanApplicationRequest request) {
        LoanApplication application = loanApplicationService.submit(customerId, request.requestedAmount(),
                request.currency(), request.termMonths());
        return LoanApplicationResponse.from(application);
    }

    @GetMapping("/{applicationId}")
    public LoanApplicationResponse getById(@PathVariable @Positive Long applicationId) {
        return LoanApplicationResponse.from(loanApplicationService.getById(applicationId));
    }
}
