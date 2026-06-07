package com.bookstore.controller;

import com.bookstore.dto.ApiResponse;
import com.bookstore.dto.BookRequestDto;
import com.bookstore.dto.BookUpdateDto;
import com.bookstore.entity.Book;
import com.bookstore.service.BookService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/books")
public class BookController {

    @Autowired
    private BookService bookService;

    @PostMapping
    public ResponseEntity<ApiResponse<Book>> addBook(@Valid @RequestBody BookRequestDto dto) {
        Book created = bookService.addBook(dto);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.<Book>builder()
                        .success(true)
                        .message("Book added successfully")
                        .data(created)
                        .build());
    }

    @PutMapping("/{isbn}")
    public ResponseEntity<ApiResponse<Book>> updateBook(
            @PathVariable String isbn,
            @Valid @RequestBody BookUpdateDto dto) {
        Book updated = bookService.updateBook(isbn, dto);
        return ResponseEntity.ok(ApiResponse.<Book>builder()
                .success(true)
                .message("Book updated successfully")
                .data(updated)
                .build());
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Book>>> findBooks(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String authorName) {
        List<Book> books = bookService.findBooks(title, authorName);
        return ResponseEntity.ok(ApiResponse.<List<Book>>builder()
                .success(true)
                .message(books.isEmpty() ? "No books found" : "Books retrieved successfully")
                .data(books)
                .build());
    }

    @DeleteMapping("/{isbn}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteBook(@PathVariable String isbn) {
        bookService.deleteBook(isbn);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(true)
                .message("Book with ISBN " + isbn + " deleted successfully")
                .build());
    }
}
