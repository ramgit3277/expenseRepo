package com.example.ExpenseService.dto;
import lombok.*;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor 
@AllArgsConstructor 
@Builder
public class ReceiptDto {
    private Long id;
    private String filename;
    private String url;
    private String mimeType;
    private Long size;
}
