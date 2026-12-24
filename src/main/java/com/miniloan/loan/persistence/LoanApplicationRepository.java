package com.miniloan.loan.persistence;

import com.miniloan.loan.domain.LoanApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {
    Optional<LoanApplication> findByIdAndCustomerId(Long id, Long customerId);
}
