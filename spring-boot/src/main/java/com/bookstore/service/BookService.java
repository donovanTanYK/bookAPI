package com.bookstore.service;

import com.bookstore.dto.AuthorDto;
import com.bookstore.dto.BookRequestDto;
import com.bookstore.dto.BookUpdateDto;
import com.bookstore.entity.Author;
import com.bookstore.entity.Book;
import com.bookstore.exception.BookAlreadyExistsException;
import com.bookstore.exception.BookNotFoundException;
import com.bookstore.repository.BookRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class BookService {

    @Autowired
    private BookRepository bookRepository;

    
    @Transactional
    public Book addBook(BookRequestDto dto) {
        if (bookRepository.existsById(dto.getIsbn())) {
            throw new BookAlreadyExistsException(dto.getIsbn());
        }
        Book book = Book.builder()
                .isbn(dto.getIsbn())
                .title(dto.getTitle())
                .year(dto.getYear())
                .price(dto.getPrice())
                .genre(dto.getGenre())
                .build();

        List<Author> authors = dto.getAuthors().stream()
                .map(a -> Author.builder()
                        .name(a.getName())
                        .birthday(a.getBirthday())
                        .book(book)
                        .build())
                .collect(Collectors.toList());
        book.getAuthors().addAll(authors);

        return bookRepository.save(book);
    }


    @Transactional
    public Book updateBook(String isbn, BookUpdateDto dto) {
        Book book = bookRepository.findById(isbn)
                .orElseThrow(() -> new BookNotFoundException(isbn));

        if (dto.getTitle() != null)  book.setTitle(dto.getTitle());
        if (dto.getYear()  != null)  book.setYear(dto.getYear());
        if (dto.getPrice() != null)  book.setPrice(dto.getPrice());
        if (dto.getGenre() != null)  book.setGenre(dto.getGenre());

        if (dto.getAuthors() != null && !dto.getAuthors().isEmpty()) {
            List<Author> newAuthors = dto.getAuthors().stream()
                    .map(a -> Author.builder()
                            .name(a.getName())
                            .birthday(a.getBirthday())
                            .book(book)
                            .build())
                    .collect(Collectors.toList());
            book.setAuthors(newAuthors);
        }

        return bookRepository.save(book);
    }

    
    public List<Book> findBooks(String title, String authorName) {
        if (title != null && authorName != null) {
            return bookRepository.findByTitleAndAuthorName(title, authorName);
        } else if (title != null) {
            return bookRepository.findByTitle(title);
        } else if (authorName != null) {
            return bookRepository.findByAuthorName(authorName);
        }
        
        return bookRepository.findAll();
    }

    
    @Transactional
    public void deleteBook(String isbn) {
        if (!bookRepository.existsById(isbn)) {
            throw new BookNotFoundException(isbn);
        }
        bookRepository.deleteById(isbn);
    }
}
