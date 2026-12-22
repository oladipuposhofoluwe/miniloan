package com.miniloan.loanapplication;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record SubmitLoanApplicationRequest(
        @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal requestedAmount,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
        @Positive int termMonths
) {}
