package com.example.ExpenseService.repo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.example.ExpenseService.entity.ExpenseClaim;
import com.example.ExpenseService.entity.ExpenseStatus;

import jakarta.persistence.LockModeType;
import java.util.Optional;

import java.util.List;

public interface ExpenseClaimRepository extends JpaRepository<ExpenseClaim, Long>{
	Optional<ExpenseClaim> findByClaimNumber(String claimNumber);
    List<ExpenseClaim> findByEmployeeIdAndStatus(Long employeeId, ExpenseStatus status);
    boolean existsByDuplicateHashAndStatusNot(String duplicateHash, ExpenseStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ExpenseClaim e where e.id = :id")
    Optional<ExpenseClaim> findByIdForUpdate(Long id);
    List<ExpenseClaim> findByEmployeeId(Long employeeId);

}
