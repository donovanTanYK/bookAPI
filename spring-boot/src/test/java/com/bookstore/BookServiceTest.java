package com.bookstore;

import com.bookstore.dto.AuthorDto;
import com.bookstore.dto.BookRequestDto;
import com.bookstore.dto.BookUpdateDto;
import com.bookstore.entity.Book;
import com.bookstore.exception.BookAlreadyExistsException;
import com.bookstore.exception.BookNotFoundException;
import com.bookstore.repository.BookRepository;
import com.bookstore.service.BookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @InjectMocks
    private BookService bookService;

    private BookRequestDto sampleRequest;

    @BeforeEach
    void setUp() {
        AuthorDto author = new AuthorDto();
        author.setName("Brendon Tan");
        author.setBirthday(LocalDate.of(1903, 6, 25));

        sampleRequest = new BookRequestDto();
        sampleRequest.setIsbn("978-0451524935");
        sampleRequest.setTitle("1984");
        sampleRequest.setYear(1949);
        sampleRequest.setPrice(9.99);
        sampleRequest.setGenre("Dystopian");
        sampleRequest.setAuthors(List.of(author));
    }

    // --- addBook ---

    @Test
    void addBook_success() {
        when(bookRepository.existsById("978-0451524935")).thenReturn(false);
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        Book result = bookService.addBook(sampleRequest);

        assertThat(result.getIsbn()).isEqualTo("978-0451524935");
        assertThat(result.getTitle()).isEqualTo("1984");
        assertThat(result.getAuthors()).hasSize(1);
        assertThat(result.getAuthors().get(0).getName()).isEqualTo("Brendon Tan");
        verify(bookRepository).save(any(Book.class));
    }

    @Test
    void addBook_throwsWhenIsbnExists() {
        when(bookRepository.existsById("978-0451524935")).thenReturn(true);

        assertThatThrownBy(() -> bookService.addBook(sampleRequest))
                .isInstanceOf(BookAlreadyExistsException.class)
                .hasMessageContaining("978-0451524935");

        verify(bookRepository, never()).save(any());
    }

    // --- updateBook ---

    @Test
    void updateBook_success() {
        Book existing = Book.builder()
                .isbn("978-0451524935").title("1984").year(1949).price(9.99).genre("Dystopian")
                .build();

        when(bookRepository.findById("978-0451524935")).thenReturn(Optional.of(existing));
        when(bookRepository.save(any(Book.class))).thenAnswer(inv -> inv.getArgument(0));

        BookUpdateDto update = new BookUpdateDto();
        update.setPrice(12.99);
        update.setTitle("Nineteen Eighty-Four");

        Book result = bookService.updateBook("978-0451524935", update);

        assertThat(result.getPrice()).isEqualTo(12.99);
        assertThat(result.getTitle()).isEqualTo("Nineteen Eighty-Four");
        assertThat(result.getGenre()).isEqualTo("Dystopian"); // unchanged
    }

    @Test
    void updateBook_throwsWhenNotFound() {
        when(bookRepository.findById("bad-isbn")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.updateBook("bad-isbn", new BookUpdateDto()))
                .isInstanceOf(BookNotFoundException.class)
                .hasMessageContaining("bad-isbn");
    }

    // --- findBooks ---

    @Test
    void findBooks_noFilters_returnsAll() {
        Book b1 = Book.builder().isbn("111").title("A").year(2000).price(5.0).genre("X").build();
        Book b2 = Book.builder().isbn("222").title("B").year(2001).price(6.0).genre("Y").build();
        when(bookRepository.findAll()).thenReturn(List.of(b1, b2));

        List<Book> result = bookService.findBooks(null, null);

        assertThat(result).hasSize(2);
    }

    @Test
    void findBooks_byTitle() {
        Book b = Book.builder().isbn("111").title("1984").year(1949).price(9.99).genre("Dystopian").build();
        when(bookRepository.findByTitle("1984")).thenReturn(List.of(b));

        List<Book> result = bookService.findBooks("1984", null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("1984");
    }

    @Test
    void findBooks_byAuthor() {
        Book b = Book.builder().isbn("111").title("1984").year(1949).price(9.99).genre("Dystopian").build();
        when(bookRepository.findByAuthorName("Brendon Tan")).thenReturn(List.of(b));

        List<Book> result = bookService.findBooks(null, "Brendon Tan");

        assertThat(result).hasSize(1);
    }

    // --- deleteBook ---

    @Test
    void deleteBook_success() {
        when(bookRepository.existsById("978-0451524935")).thenReturn(true);

        bookService.deleteBook("978-0451524935");

        verify(bookRepository).deleteById("978-0451524935");
    }

    @Test
    void deleteBook_throwsWhenNotFound() {
        when(bookRepository.existsById("bad-isbn")).thenReturn(false);

        assertThatThrownBy(() -> bookService.deleteBook("bad-isbn"))
                .isInstanceOf(BookNotFoundException.class)
                .hasMessageContaining("bad-isbn");

        verify(bookRepository, never()).deleteById(any());
    }
}
