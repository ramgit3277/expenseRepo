package com.example.ExpenseService.serviceImpl;
import lombok.RequiredArgsConstructor;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.ExpenseService.dto.CreateExpenseDto;
import com.example.ExpenseService.dto.DuplicateCheckRequest;
import com.example.ExpenseService.dto.ExpenseDto;
import com.example.ExpenseService.dto.ReceiptDto;
import com.example.ExpenseService.dto.UpdateExpenseDto;
import com.example.ExpenseService.entity.ExpenseCategory;
import com.example.ExpenseService.entity.ExpenseClaim;
import com.example.ExpenseService.entity.ExpenseStatus;
import com.example.ExpenseService.entity.Receipt;
import com.example.ExpenseService.exception.ResourceNotFoundException;
import com.example.ExpenseService.repo.ExpenseCategoryRepository;
import com.example.ExpenseService.repo.ExpenseClaimRepository;
import com.example.ExpenseService.repo.ReceiptRepository;
import com.example.ExpenseService.service.ExpenseService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExpenseServiceImp implements ExpenseService{
	@Autowired
	private  ExpenseClaimRepository expenseRepo;
	@Autowired
    private  ExpenseCategoryRepository categoryRepo;
	@Autowired
    private  ReceiptRepository receiptRepo;
	@Autowired
    private  ModelMapper mapper;
    private  EntityManager em;

    @Transactional
    public ExpenseDto createExpense(CreateExpenseDto dto) {
        ExpenseClaim e = ExpenseClaim.builder()
                .claimNumber(generateClaimNumber())
                .employeeId(dto.getEmployeeId())
                .amount(dto.getAmount())
                .currency(dto.getCurrency())
                .categoryId(dto.getCategoryId())
                .status(ExpenseStatus.DRAFT)
                .build();
        ExpenseClaim saved = expenseRepo.save(e);
        return toDto(saved);
    }

    @Transactional
    public ExpenseDto updateExpense(UpdateExpenseDto dto) {
        ExpenseClaim e = expenseRepo.findById(dto.getId()).orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
        if (!Objects.equals(e.getVersion(), dto.getVersion())) {
            throw new IllegalStateException("Version mismatch");
        }
        e.setAmount(dto.getAmount());
        e.setCurrency(dto.getCurrency());
        e.setCategoryId(dto.getCategoryId());
        ExpenseClaim saved = expenseRepo.save(e);
        return toDto(saved);
    }

	    public ExpenseDto getExpense(Long id) {
	        ExpenseClaim e = expenseRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
	        return toDto(e);
	    }

	    public List<ExpenseDto> listExpenses(Long employeeId, String status) {
	        List<ExpenseClaim> list;
	        if (employeeId != null && status != null) {
	            list = expenseRepo.findByEmployeeIdAndStatus(employeeId, ExpenseStatus.valueOf(status));
	        } else if (employeeId != null) {
	            list = expenseRepo.findByEmployeeId(employeeId);
	        } else {
	            list = expenseRepo.findAll();
	        }
	        return list.stream().map(this::toDto).collect(Collectors.toList());
	    }

	    @Transactional
	    public ReceiptDto uploadReceipt(Long expenseId, Path localFile, String filename, String mimeType, long size) {
	        ExpenseClaim expense = expenseRepo.findById(expenseId).orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
	        try {
	            Path storageDir = Path.of(System.getProperty("user.home"), "expense-storage");
	            Files.createDirectories(storageDir);
	            long random = Math.abs(ThreadLocalRandom.current().nextLong());
		        String num = Long.toString(random);
	            Path target = storageDir.resolve(num + "_" + filename);
	            Files.copy(localFile, target, StandardCopyOption.REPLACE_EXISTING);
	            String url = target.toUri().toString();
	            Receipt r = Receipt.builder()
	                    .expenseClaim(expense)
	                    .filename(filename)
	                    .url(url)
	                    .mimeType(mimeType)
	                    .size(size)
	                    .build();
	            receiptRepo.save(r);
	            List<Receipt> receipts = expense.getReceipts();
	            if (receipts == null) receipts = new ArrayList<>();
	            receipts.add(r);
	            expense.setReceipts(receipts);
	            expenseRepo.save(expense);
	            return mapper.map(r, ReceiptDto.class);
	        } 
	        catch (Exception ex) {
	            throw new RuntimeException("Failed to store file", ex);
	        }
	    }

	    private String generateClaimNumber() {
	        long random = Math.abs(ThreadLocalRandom.current().nextLong());
	        String num = Long.toString(random);
	        return "CLM-" + num.substring(0, 8).toUpperCase();
	    }

	    private String computeDuplicateHash(Long employeeId, BigDecimal amount, Instant date, Long categoryId) {
	        try {
	            MessageDigest md = MessageDigest.getInstance("SHA-256");
	            String input = employeeId + "|" + amount + "|" + (date==null?"":date.toString()) + "|" + categoryId;
	            byte[] digest = md.digest(input.getBytes());
	            StringBuilder sb = new StringBuilder();
	            for (byte b : digest) sb.append(String.format("%02x", b));
	            return sb.toString();
	        } catch (Exception ex) {
	            throw new RuntimeException(ex);
	        }
	    }

	    @Transactional
	    public boolean duplicateCheck(DuplicateCheckRequest req) {
	        String dh = computeDuplicateHash(req.getEmployeeId(), req.getAmount(), req.getDate(), req.getCategoryId());
	        return expenseRepo.existsByDuplicateHashAndStatusNot(dh, ExpenseStatus.REJECTED);
	    }

	    @Transactional
	    public List<ExpenseDto> duplicateSearch(DuplicateCheckRequest req) {
	        String dh = computeDuplicateHash(req.getEmployeeId(), req.getAmount(), req.getDate(), req.getCategoryId());
	        List<ExpenseClaim> list = expenseRepo.findAll().stream().filter(e -> dh.equals(e.getDuplicateHash())).collect(Collectors.toList());
	        return list.stream().map(this::toDto).collect(Collectors.toList());
	    }

	    @Transactional
	    public void submitExpense(Long id, Long submitterId) {
	        ExpenseClaim e = expenseRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
	        if (e.getAmount().compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Amount must be > 0");
	        ExpenseCategory cat = null;
	        if (e.getCategoryId() != null) {
	            cat = categoryRepo.findById(e.getCategoryId()).orElseThrow(() -> new ResourceNotFoundException("Category not found"));
	            if (cat.getMaxLimit() != null && e.getAmount().compareTo(cat.getMaxLimit()) > 0) {
	                throw new IllegalArgumentException("Amount exceeds category max limit");
	            }
	            if (cat.getRequireReceiptAbove() != null && e.getAmount().compareTo(cat.getRequireReceiptAbove()) > 0) {
	                if (e.getReceipts() == null || e.getReceipts().isEmpty()) throw new IllegalArgumentException("Receipt required for this amount");
	            }
	        }
	        String dh = computeDuplicateHash(e.getEmployeeId(), e.getAmount(), e.getCreatedAt(), e.getCategoryId());
	        if (expenseRepo.existsByDuplicateHashAndStatusNot(dh, ExpenseStatus.REJECTED)) {
	            throw new IllegalStateException("Duplicate expense found");
	        }
	        e.setDuplicateHash(dh);
	        e.setStatus(ExpenseStatus.SUBMITTED);
	        e.setSubmittedAt(Instant.now());
	        expenseRepo.save(e);
	        // publish approval event (stub)
	    }

	    @Transactional
	    public void markApproved(Long id, Long approverId) {
	        ExpenseClaim e = expenseRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
	        e.setStatus(ExpenseStatus.APPROVED);
	        expenseRepo.save(e);
	    }

	    @Transactional
	    public void markRejected(Long id, Long approverId, String reason) {
	        ExpenseClaim e = expenseRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
	        e.setStatus(ExpenseStatus.REJECTED);
	        expenseRepo.save(e);
	    }

	    @Transactional
	    public void finalizeAndCreatePayout(Long id, String payoutReference) {
	        ExpenseClaim e = em.find(ExpenseClaim.class, id, LockModeType.PESSIMISTIC_WRITE);
	        if (e == null) throw new ResourceNotFoundException("Expense not found");
	        if (e.getStatus() == ExpenseStatus.PAID) throw new IllegalStateException("Already paid");
	        e.setStatus(ExpenseStatus.PAID);
	        e.setPaidAt(Instant.now());
	        e.setPayoutReference(payoutReference);
	        expenseRepo.save(e);
	    }

	    private ExpenseDto toDto(ExpenseClaim e) {
	        ExpenseDto dto = mapper.map(e, ExpenseDto.class);
	        if (e.getReceipts() != null) {
	            dto.setReceipts(e.getReceipts().stream().map(r -> mapper.map(r, ReceiptDto.class)).collect(Collectors.toList()));
	        }
	        dto.setStatus(e.getStatus().name());
	        return dto;
	    }

}
