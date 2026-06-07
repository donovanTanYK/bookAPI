package com.bookstore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import lombok.Data;

import java.time.LocalDate;

@Data
public class AuthorDto {

    @NotBlank(message = "Author name must not be blank")
    private String name;

    @NotNull(message = "Author birthday must not be null")
    @Past(message = "Birthday must be a past date")
    private LocalDate birthday;
}
