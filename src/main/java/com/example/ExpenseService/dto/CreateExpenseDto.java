package com.example.ExpenseService.dto;
import lombok.*;
import jakarta.persistence.Column;
import java.math.BigDecimal;


@Getter 
@Setter 
@NoArgsConstructor 
@AllArgsConstructor 
@Builder
public class CreateExpenseDto {
		@Column(nullable = false)
	    private Long employeeId;

		@Column(nullable = false)
	    private BigDecimal amount;

	    private String currency;

	    private Long categoryId;

}
