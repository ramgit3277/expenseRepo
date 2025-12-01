package com.example.ExpenseService.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.ExpenseService.entity.ExpenseCategory;

public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, Long>{

}
