package com.bookstore.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "books")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Book {

    @Id
    @Column(name = "isbn", nullable = false, length = 20)
    @NotBlank(message = "ISBN must not be blank")
    private String isbn;

    @Column(name = "title", nullable = false)
    @NotBlank(message = "Title must not be blank")
    private String title;

    @Column(name = "year", nullable = false)
    @NotNull(message = "Year must not be null")
    @Min(value = 1000, message = "Year must be a valid 4-digit year")
    @Max(value = 9999, message = "Year must be a valid 4-digit year")
    private Integer year;

    @Column(name = "price", nullable = false)
    @NotNull(message = "Price must not be null")
    @Positive(message = "Price must be positive")
    private Double price;

    @Column(name = "genre", nullable = false)
    @NotBlank(message = "Genre must not be blank")
    private String genre;

    @OneToMany(mappedBy = "book", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<Author> authors = new ArrayList<>();

    
    public void setAuthors(List<Author> authors) {
        this.authors.clear();
        if (authors != null) {
            authors.forEach(a -> a.setBook(this));
            this.authors.addAll(authors);
        }
    }
}
