package com.bookstore.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

@Data
public class BookRequestDto {

    @NotBlank(message = "ISBN must not be blank")
    private String isbn;

    @NotBlank(message = "Title must not be blank")
    private String title;

    @NotNull(message = "Year must not be null")
    @Min(value = 1000, message = "Year must be a valid 4-digit year")
    @Max(value = 9999, message = "Year must be a valid 4-digit year")
    private Integer year;

    @NotNull(message = "Price must not be null")
    @Positive(message = "Price must be positive")
    private Double price;

    @NotBlank(message = "Genre must not be blank")
    private String genre;

    @Valid
    @NotEmpty(message = "A book must have at least one author")
    private List<AuthorDto> authors;
}
