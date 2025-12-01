package com.example.ExpenseService.repo;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.ExpenseService.entity.Receipt;

import java.util.List;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {
    List<Receipt> findByExpenseClaimId(Long expenseClaimId);

}
