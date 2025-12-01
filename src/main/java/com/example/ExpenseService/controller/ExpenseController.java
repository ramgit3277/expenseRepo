package com.example.ExpenseService.controller;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.example.ExpenseService.dto.CreateExpenseDto;
import com.example.ExpenseService.dto.DuplicateCheckRequest;
import com.example.ExpenseService.dto.ExpenseDto;
import com.example.ExpenseService.dto.ReceiptDto;
import com.example.ExpenseService.dto.UpdateExpenseDto;
import com.example.ExpenseService.response.ApiResponse;
import com.example.ExpenseService.service.ExpenseService;


import jakarta.validation.Valid;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@RestController
@RequestMapping("/expenses")
@RequiredArgsConstructor
@Validated
public class ExpenseController {
	private final ExpenseService service;

    @PostMapping
    public ResponseEntity<ApiResponse<ExpenseDto>> create(@Valid @RequestBody CreateExpenseDto dto) {
    	ApiResponse<ExpenseDto> response = new ApiResponse<ExpenseDto>();
    	ExpenseDto expense = service.createExpense(dto);
    	if(expense!=null) {
    		response.setCode(200);
        	response.setMessage("Expense Created Successfully");
        	response.setData(expense);
        	return new ResponseEntity<ApiResponse<ExpenseDto>>(response, HttpStatus.OK);
    	}
    	else {
    		response.setCode(500);
        	response.setMessage("Expense Creation Failed");
        	response.setData(null);
        	return new ResponseEntity<ApiResponse<ExpenseDto>>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    	}        
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ExpenseDto>> update(@PathVariable Long id, @Valid @RequestBody UpdateExpenseDto dto) {
        if (!id.equals(dto.getId())) throw new IllegalArgumentException("ID mismatch");
        ApiResponse<ExpenseDto> response = new ApiResponse<ExpenseDto>();
        ExpenseDto updateExpense = service.updateExpense(dto);
        if(updateExpense!=null) {
    		response.setCode(200);
        	response.setMessage("Expense Updated Successfully");
        	response.setData(updateExpense);
        	return new ResponseEntity<ApiResponse<ExpenseDto>>(response, HttpStatus.OK);
    	}
    	else {
    		response.setCode(500);
        	response.setMessage("Expense Updation Failed");
        	response.setData(null);
        	return new ResponseEntity<ApiResponse<ExpenseDto>>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    	}
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<ApiResponse<String>> submit(@PathVariable Long id, @RequestParam Long submitterId) {
        ApiResponse<String> response = new ApiResponse<String>();
        service.submitExpense(id, submitterId);
		response.setCode(200);
    	response.setMessage("Expense Submitted Successfully");
    	response.setData(null);
    	return new ResponseEntity<ApiResponse<String>>(response, HttpStatus.OK);
    	
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ExpenseDto>> get(@PathVariable Long id) {
    	ExpenseDto expense = service.getExpense(id);
    	ApiResponse<ExpenseDto> response = new ApiResponse<ExpenseDto>();
        if(expense!=null) {
    		response.setCode(200);
        	response.setMessage("Expenses Fetched Successfully");
        	response.setData(expense);
        	return new ResponseEntity<ApiResponse<ExpenseDto>>(response, HttpStatus.OK);
    	}
    	else {
    		response.setCode(500);
        	response.setMessage("Expense Fetch Failed");
        	response.setData(null);
        	return new ResponseEntity<ApiResponse<ExpenseDto>>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    	}
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ExpenseDto>>> list(@RequestParam(required = false) Long employeeId, @RequestParam(required = false) String status) {
        List<ExpenseDto> listExpenses = service.listExpenses(employeeId, status);
        ApiResponse<List<ExpenseDto>> response = new ApiResponse<List<ExpenseDto>>();
        if(!listExpenses.isEmpty()) {
    		response.setCode(200);
        	response.setMessage("Expenses Fetched Successfully");
        	response.setData(listExpenses);
        	return new ResponseEntity<ApiResponse<List<ExpenseDto>>>(response, HttpStatus.OK);
    	}
    	else {
    		response.setCode(500);
        	response.setMessage("Expense Fetch Failed");
        	response.setData(null);
        	return new ResponseEntity<ApiResponse<List<ExpenseDto>>>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    	}
    }

    @PostMapping("/{id}/attachments")
    public ResponseEntity<ApiResponse<ReceiptDto>> upload(@PathVariable Long id, @RequestParam("file") MultipartFile file) throws Exception {
        Path tmp = Files.createTempFile("upload", "tmp");
        file.transferTo(tmp.toFile());
        ReceiptDto r = service.uploadReceipt(id, tmp, file.getOriginalFilename(), file.getContentType(), file.getSize());
        Files.deleteIfExists(tmp);
        ApiResponse<ReceiptDto> response = new ApiResponse<ReceiptDto>();
        if(r!=null) {
    		response.setCode(200);
        	response.setMessage("Recipt Uploaded Successfully");
        	response.setData(r);
        	return new ResponseEntity<ApiResponse<ReceiptDto>>(response, HttpStatus.OK);
    	}
    	else {
    		response.setCode(500);
        	response.setMessage("Recipt Upload Failed");
        	response.setData(null);
        	return new ResponseEntity<ApiResponse<ReceiptDto>>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    	}
    }

    @PostMapping("/{id}/duplicate-check")
    public ResponseEntity<ApiResponse<Boolean>> duplicateCheck(@PathVariable Long id) {
        ExpenseDto e = service.getExpense(id);
        DuplicateCheckRequest req = DuplicateCheckRequest.builder()
                .employeeId(e.getEmployeeId())
                .amount(e.getAmount())
                .date(e.getCreatedAt())
                .categoryId(e.getCategoryId())
                .build();
        boolean dup = service.duplicateCheck(req);
        ApiResponse<Boolean> response = new ApiResponse<Boolean>();
        if(dup) {
    		response.setCode(200);
        	response.setMessage("Recipt Uploaded Successfully");
        	response.setData(dup);
        	return new ResponseEntity<ApiResponse<Boolean>>(response, HttpStatus.OK);
    	}
    	else {
    		response.setCode(500);
        	response.setMessage("Recipt Upload Failed");
        	response.setData(null);
        	return new ResponseEntity<ApiResponse<Boolean>>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    	}
    }

    @PostMapping("/{id}/finalize")
    public ResponseEntity<ApiResponse<Void>> finalize(@PathVariable Long id, @RequestParam String payoutRef) {
        service.finalizeAndCreatePayout(id, payoutRef);        
        ApiResponse<Void> response = new ApiResponse<Void>();
		response.setCode(200);
    	response.setMessage("Expense Submitted Successfully");
    	response.setData(null);
    	return new ResponseEntity<ApiResponse<Void>>(response, HttpStatus.OK);
    }

}
