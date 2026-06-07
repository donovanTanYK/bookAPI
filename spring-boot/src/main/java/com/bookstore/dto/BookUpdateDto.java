package com.bookstore.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

@Data
public class BookUpdateDto {


    private String title;

    @Min(value = 1000, message = "Year must be a valid 4-digit year")
    @Max(value = 9999, message = "Year must be a valid 4-digit year")
    private Integer year;

    @Positive(message = "Price must be positive")
    private Double price;

    private String genre;

    @Valid
    private List<AuthorDto> authors;
}
