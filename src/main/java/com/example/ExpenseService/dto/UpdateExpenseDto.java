package com.example.ExpenseService.dto;

import lombok.*;
import jakarta.persistence.Column;
import java.math.BigDecimal;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class UpdateExpenseDto {
    @Column(nullable = false)
    private Long id;
    @Column(nullable = false)
    private Long version;
    @Column(nullable = false)
    private BigDecimal amount;

    private String currency;

    private Long categoryId;
}


