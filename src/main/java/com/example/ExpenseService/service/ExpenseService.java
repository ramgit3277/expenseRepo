package com.example.ExpenseService.service;
import java.util.List;

import com.example.ExpenseService.dto.CreateExpenseDto;
import com.example.ExpenseService.dto.DuplicateCheckRequest;
import com.example.ExpenseService.dto.ExpenseDto;
import com.example.ExpenseService.dto.ReceiptDto;
import com.example.ExpenseService.dto.UpdateExpenseDto;

public interface ExpenseService {
	 ExpenseDto createExpense(CreateExpenseDto dto);
	    ExpenseDto updateExpense(UpdateExpenseDto dto);
	    ExpenseDto getExpense(Long id);
	    List<ExpenseDto> listExpenses(Long employeeId, String status);
	    ReceiptDto uploadReceipt(Long expenseId, java.nio.file.Path localFile, String filename, String mimeType, long size);
	    boolean duplicateCheck(DuplicateCheckRequest req);
	    List<ExpenseDto> duplicateSearch(DuplicateCheckRequest req);
	    void submitExpense(Long id, Long submitterId);
	    void markApproved(Long id, Long approverId);
	    void markRejected(Long id, Long approverId, String reason);
	    void finalizeAndCreatePayout(Long id, String payoutReference);
}
