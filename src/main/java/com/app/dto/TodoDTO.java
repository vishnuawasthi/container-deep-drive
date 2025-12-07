package com.app.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * Todo DTO (Data Transfer Object)
 * ===============================
 * Used for transferring todo data between API layer and business logic layer.
 * Provides a clean interface for API requests and responses.
 * 
 * Fields mirror the Todo entity but can be used independently
 * to control what data is exposed through the API.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TodoDTO {

    private Long id;
    private String title;
    private String description;
    private LocalDateTime dueDate;
    private LocalDateTime createdDate;
    private LocalDateTime updatedDate;
    private String status;
}
