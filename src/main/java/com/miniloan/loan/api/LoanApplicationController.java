package com.miniloan.loan.api;

import com.miniloan.loan.application.LoanApplicationService;
import com.miniloan.loan.domain.LoanApplication;
import com.miniloan.security.application.AuthenticatedUserPrincipal;
import com.miniloan.security.domain.UserAccount;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoanApplicationResponse submit(@Valid @RequestBody SubmitLoanApplicationRequest request,
                                          @AuthenticationPrincipal AuthenticatedUserPrincipal principal) {
        LoanApplication application = loanApplicationService.submit(request.targetUserId(), request.amount(),
                request.currency(), request.tenureMonths(), principal.userId(),
                principal.role() == UserAccount.Role.ADMIN);
        return LoanApplicationResponse.from(application);
    }

    @GetMapping("/{applicationId}")
    public LoanApplicationResponse getById(@PathVariable @Positive Long applicationId,
                                           @AuthenticationPrincipal AuthenticatedUserPrincipal principal) {
        return LoanApplicationResponse.from(loanApplicationService.getById(applicationId, principal.customerId(),
                principal.role() == UserAccount.Role.ADMIN));
    }
}
