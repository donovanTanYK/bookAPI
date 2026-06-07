package com.bookstore;

import com.bookstore.dto.AuthorDto;
import com.bookstore.dto.BookRequestDto;
import com.bookstore.dto.BookUpdateDto;
import com.bookstore.dto.LoginRequest;
import com.bookstore.entity.User;
import com.bookstore.repository.BookRepository;
import com.bookstore.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BookstoreApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private UserRepository userRepository;

    // Tokens shared across all tests
    private static String adminToken;
    private static String userToken;

    // ISBNs inserted by this test run — tracked so we only clean up our own books
    private static final List<String> insertedIsbns = new ArrayList<>();

    // Unique prefix per test run so re-runs never collide with previous run's data
    private static final String RUN_ID = String.valueOf(System.currentTimeMillis()).substring(7); // 6 digits

    // ---------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------

    private String isbn(String suffix) {
        return "TEST-" + RUN_ID + "-" + suffix;
    }

    private BookRequestDto buildBookRequest(String isbn, String title) {
        AuthorDto author = new AuthorDto();
        author.setName("Brendon Tay");
        author.setBirthday(LocalDate.of(1903, 6, 25));

        BookRequestDto dto = new BookRequestDto();
        dto.setIsbn(isbn);
        dto.setTitle(title);
        dto.setYear(1949);
        dto.setPrice(9.99);
        dto.setGenre("Dystopian");
        dto.setAuthors(List.of(author));
        return dto;
    }

    private BookRequestDto buildBookRequestWithAuthors(String isbn, String title, List<AuthorDto> authors) {
        BookRequestDto dto = new BookRequestDto();
        dto.setIsbn(isbn);
        dto.setTitle(title);
        dto.setYear(2000);
        dto.setPrice(14.99);
        dto.setGenre("Fiction");
        dto.setAuthors(authors);
        return dto;
    }

    private AuthorDto makeAuthor(String name, LocalDate birthday) {
        AuthorDto a = new AuthorDto();
        a.setName(name);
        a.setBirthday(birthday);
        return a;
    }

    private String toJson(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    /** Insert a book via the API and track its ISBN for cleanup. */
    private void insertBook(String isbn, String title) throws Exception {
        ensureTokens();
        mockMvc.perform(post("/api/books")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(toJson(buildBookRequest(isbn, title))));
        insertedIsbns.add(isbn);
    }

    /** Login and cache tokens if not already set. */
    private void ensureTokens() throws Exception {
        if (adminToken == null) {
            LoginRequest req = new LoginRequest();
            req.setUsername("admin_user");
            req.setPassword("admin123");
            MvcResult r = mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(req)))
                    .andReturn();
            adminToken = objectMapper.readTree(r.getResponse().getContentAsString())
                    .path("data").path("token").asText();
        }
        if (userToken == null) {
            LoginRequest req = new LoginRequest();
            req.setUsername("regular_user");
            req.setPassword("user123");
            MvcResult r = mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(toJson(req)))
                    .andReturn();
            userToken = objectMapper.readTree(r.getResponse().getContentAsString())
                    .path("data").path("token").asText();
        }
    }

    // ---------------------------------------------------------------
    // Setup / teardown
    // ---------------------------------------------------------------

    @BeforeEach
    void seedUsers() {
        if (userRepository.findByUsername("admin_user").isEmpty()) {
            userRepository.save(User.builder()
                    .username("admin_user").password("admin123").role("ROLE_ADMIN").build());
        }
        if (userRepository.findByUsername("regular_user").isEmpty()) {
            userRepository.save(User.builder()
                    .username("regular_user").password("user123").role("ROLE_USER").build());
        }
    }

    // No @AfterEach cleanup — data stays in DB as proof of test execution.
    // Books from previous test runs use unique RUN_ID prefixed ISBNs so they
    // never collide with the current run.

    // ---------------------------------------------------------------
    // 1. Authentication
    // ---------------------------------------------------------------

    @Test
    @Order(1)
    void login_admin_success() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setUsername("admin_user");
        req.setPassword("admin123");

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andExpect(jsonPath("$.data.role").value("ROLE_ADMIN"))
                .andReturn();

        adminToken = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    @Test
    @Order(2)
    void login_regularUser_success() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setUsername("regular_user");
        req.setPassword("user123");

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("ROLE_USER"))
                .andReturn();

        userToken = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("data").path("token").asText();
    }

    @Test
    @Order(3)
    void login_wrongPassword_returns401() throws Exception {
        LoginRequest req = new LoginRequest();
        req.setUsername("admin_user");
        req.setPassword("wrongpassword");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(req)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @Order(4)
    void login_missingFields_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------
    // 2. Add Book
    // ---------------------------------------------------------------

    @Test
    @Order(5)
    void addBook_success_returns201() throws Exception {
        ensureTokens();
        String isbn = isbn("ADD-001");
        BookRequestDto dto = buildBookRequest(isbn, "1984");

        mockMvc.perform(post("/api/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.isbn").value(isbn))
                .andExpect(jsonPath("$.data.title").value("1984"))
                .andExpect(jsonPath("$.data.authors[0].name").value("Brendon Tay"));

        insertedIsbns.add(isbn);
    }

    @Test
    @Order(6)
    void addBook_duplicateIsbn_returns409() throws Exception {
        ensureTokens();
        // Insert fresh book, then try inserting same ISBN again
        String isbn = isbn("ADD-002");
        BookRequestDto dto = buildBookRequest(isbn, "Animal Farm");

        mockMvc.perform(post("/api/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(dto)))
                .andExpect(status().isCreated());
        insertedIsbns.add(isbn);

        // Duplicate — must return 409
        mockMvc.perform(post("/api/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(dto)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(containsString(isbn)));
    }

    @Test
    @Order(7)
    void addBook_noToken_returns403() throws Exception {
        BookRequestDto dto = buildBookRequest(isbn("ADD-003"), "Brave New World");

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(dto)))
                .andExpect(status().isForbidden());
    }

    @Test
    @Order(8)
    void addBook_blankTitle_returns400() throws Exception {
        ensureTokens();
        BookRequestDto dto = buildBookRequest(isbn("ADD-004"), "");

        mockMvc.perform(post("/api/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.title").exists());
    }

    @Test
    @Order(9)
    void addBook_noAuthors_returns400() throws Exception {
        ensureTokens();
        BookRequestDto dto = buildBookRequest(isbn("ADD-005"), "No Authors Book");
        dto.setAuthors(List.of());

        mockMvc.perform(post("/api/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.authors").exists());
    }

    @Test
    @Order(10)
    void addBook_regularUser_success() throws Exception {
        ensureTokens();
        String isbn = isbn("ADD-006");
        BookRequestDto dto = buildBookRequest(isbn, "Brave New World");

        mockMvc.perform(post("/api/books")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(dto)))
                .andExpect(status().isCreated());

        insertedIsbns.add(isbn);
    }

    // ---------------------------------------------------------------
    // 3. Update Book
    // ---------------------------------------------------------------

    @Test
    @Order(11)
    void updateBook_price_success() throws Exception {
        ensureTokens();
        String isbn = isbn("UPD-001");
        insertBook(isbn, "Old Price Book");

        BookUpdateDto update = new BookUpdateDto();
        update.setPrice(19.99);

        mockMvc.perform(put("/api/books/" + isbn)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.price").value(19.99))
                .andExpect(jsonPath("$.data.title").value("Old Price Book")); // unchanged
    }

    @Test
    @Order(12)
    void updateBook_titleAndGenre_success() throws Exception {
        ensureTokens();
        String isbn = isbn("UPD-002");
        insertBook(isbn, "Original Title");

        BookUpdateDto update = new BookUpdateDto();
        update.setTitle("Updated Title");
        update.setGenre("Classic");

        mockMvc.perform(put("/api/books/" + isbn)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Updated Title"))
                .andExpect(jsonPath("$.data.genre").value("Classic"));
    }

    @Test
    @Order(13)
    void updateBook_notFound_returns404() throws Exception {
        ensureTokens();

        mockMvc.perform(put("/api/books/NONEXISTENT-ISBN-XYZ")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(new BookUpdateDto())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @Order(14)
    void updateBook_noToken_returns403() throws Exception {
        mockMvc.perform(put("/api/books/any-isbn")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(new BookUpdateDto())))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------
    // 4. Find Books
    // ---------------------------------------------------------------

    @Test
    @Order(15)
    void findBooks_noFilter_returnsAtLeastInsertedBooks() throws Exception {
        ensureTokens();
        String isbn1 = isbn("FIND-001");
        String isbn2 = isbn("FIND-002");
        insertBook(isbn1, "Find Book One");
        insertBook(isbn2, "Find Book Two");

        mockMvc.perform(get("/api/books")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                // DB may have books from prior runs; at least our 2 must be there
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(2))));
    }

    @Test
    @Order(16)
    void findBooks_byTitle_returnsOnlyMatchingTitle() throws Exception {
        ensureTokens();
        // Use a title unique to this test run
        String uniqueTitle = "UniqueTitle-" + RUN_ID;
        String isbn = isbn("FIND-003");
        insertBook(isbn, uniqueTitle);
        insertBook(isbn("FIND-004"), "Something Else");

        mockMvc.perform(get("/api/books")
                        .param("title", uniqueTitle)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].title").value(uniqueTitle));
    }

    @Test
    @Order(17)
    void findBooks_byAuthorName_returnsMatch() throws Exception {
        ensureTokens();
        insertBook(isbn("FIND-005"), "Author Search Book");

        mockMvc.perform(get("/api/books")
                        .param("authorName", "Brendon Tay")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].authors[0].name").value("Brendon Tay"));
    }

    @Test
    @Order(18)
    void findBooks_byTitleAndAuthor_returnsExactMatch() throws Exception {
        ensureTokens();
        String uniqueTitle = "Combo-" + RUN_ID;
        String isbn = isbn("FIND-006");
        insertBook(isbn, uniqueTitle);

        mockMvc.perform(get("/api/books")
                        .param("title", uniqueTitle)
                        .param("authorName", "Brendon Tay")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].isbn").value(isbn));
    }

    @Test
    @Order(19)
    void findBooks_noMatch_returnsEmptyList() throws Exception {
        ensureTokens();

        mockMvc.perform(get("/api/books")
                        .param("title", "Nonexistent Book XYZ-" + RUN_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    @Order(20)
    void findBooks_noToken_returns403() throws Exception {
        mockMvc.perform(get("/api/books"))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------
    // 5. Delete Book
    // ---------------------------------------------------------------

    @Test
    @Order(21)
    void deleteBook_asAdmin_success() throws Exception {
        ensureTokens();
        String isbn = isbn("DEL-001");
        insertBook(isbn, "To Be Deleted");

        mockMvc.perform(delete("/api/books/" + isbn)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value(containsString(isbn)));

        // Confirm deleted
        mockMvc.perform(get("/api/books")
                        .param("title", "To Be Deleted")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.data", hasSize(0)));

        insertedIsbns.remove(isbn); // already deleted, remove from tracking
    }

    @Test
    @Order(22)
    void deleteBook_asRegularUser_returns403() throws Exception {
        ensureTokens();
        String isbn = isbn("DEL-002");
        insertBook(isbn, "Protected Book");

        mockMvc.perform(delete("/api/books/" + isbn)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
        // Book stays in DB — regular user was blocked
    }

    @Test
    @Order(23)
    void deleteBook_notFound_returns404() throws Exception {
        ensureTokens();

        mockMvc.perform(delete("/api/books/NONEXISTENT-XYZ-" + RUN_ID)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @Order(24)
    void deleteBook_noToken_returns403() throws Exception {
        mockMvc.perform(delete("/api/books/any-isbn"))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------
    // 6. Multiple Authors
    // ---------------------------------------------------------------

    @Test
    @Order(25)
    void addBook_withTwoAuthors_persistsBothAuthors() throws Exception {
        ensureTokens();
        String isbn = isbn("MULTI-001");

        List<AuthorDto> authors = List.of(
                makeAuthor("Andrew Lim",    LocalDate.of(1960, 11, 10)),
                makeAuthor("Charlie Koh", LocalDate.of(1948, 4, 28))
        );
        BookRequestDto dto = buildBookRequestWithAuthors(isbn, "Good Omens", authors);

        mockMvc.perform(post("/api/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.isbn").value(isbn))
                .andExpect(jsonPath("$.data.authors", hasSize(2)))
                .andExpect(jsonPath("$.data.authors[*].name",
                        containsInAnyOrder("Andrew Lim", "Charlie Koh")));

        insertedIsbns.add(isbn);
    }

    @Test
    @Order(26)
    void addBook_withThreeAuthors_persistsAllThree() throws Exception {
        ensureTokens();
        String isbn = isbn("MULTI-002");

        List<AuthorDto> authors = List.of(
                makeAuthor("Author One",   LocalDate.of(1970, 1, 15)),
                makeAuthor("Author Two",   LocalDate.of(1980, 5, 20)),
                makeAuthor("Author Three", LocalDate.of(1990, 9, 30))
        );
        BookRequestDto dto = buildBookRequestWithAuthors(isbn, "Three Authors Book", authors);

        mockMvc.perform(post("/api/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.authors", hasSize(3)))
                .andExpect(jsonPath("$.data.authors[*].name",
                        containsInAnyOrder("Author One", "Author Two", "Author Three")));

        insertedIsbns.add(isbn);
    }

    @Test
    @Order(27)
    void findBook_byOneOfMultipleAuthors_returnsBook() throws Exception {
        ensureTokens();
        String isbn = isbn("MULTI-003");

        List<AuthorDto> authors = List.of(
                makeAuthor("Darryl Teh", LocalDate.of(1939, 11, 18)),
                makeAuthor("Elaine Teo", LocalDate.of(1929, 10, 21))
        );
        BookRequestDto dto = buildBookRequestWithAuthors(isbn, "Co-Authored Book", authors);

        mockMvc.perform(post("/api/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(dto)))
                .andExpect(status().isCreated());
        insertedIsbns.add(isbn);

        // Should be findable by either author
        mockMvc.perform(get("/api/books")
                        .param("authorName", "Darryl Teh")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].isbn", hasItem(isbn)));

        mockMvc.perform(get("/api/books")
                        .param("authorName", "Elaine Teo")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].isbn", hasItem(isbn)));
    }

    @Test
    @Order(28)
    void updateBook_replacesAllAuthorsWithNewList() throws Exception {
        ensureTokens();
        String isbn = isbn("MULTI-004");

        // Create with 2 authors
        List<AuthorDto> originalAuthors = List.of(
                makeAuthor("Old Author One", LocalDate.of(1960, 3, 10)),
                makeAuthor("Old Author Two", LocalDate.of(1965, 7, 22))
        );
        mockMvc.perform(post("/api/books")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(buildBookRequestWithAuthors(isbn, "Multi-Author Update Book", originalAuthors))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.authors", hasSize(2)));
        insertedIsbns.add(isbn);

        // Update: replace with 3 different authors
        List<AuthorDto> newAuthors = List.of(
                makeAuthor("New Author One",   LocalDate.of(1975, 1, 5)),
                makeAuthor("New Author Two",   LocalDate.of(1980, 6, 15)),
                makeAuthor("New Author Three", LocalDate.of(1985, 12, 25))
        );
        BookUpdateDto update = new BookUpdateDto();
        update.setAuthors(newAuthors);

        mockMvc.perform(put("/api/books/" + isbn)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(update)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authors", hasSize(3)))
                .andExpect(jsonPath("$.data.authors[*].name",
                        containsInAnyOrder("New Author One", "New Author Two", "New Author Three")))
                // Old authors must be gone
                .andExpect(jsonPath("$.data.authors[*].name",
                        not(hasItem("Old Author One"))))
                .andExpect(jsonPath("$.data.authors[*].name",
                        not(hasItem("Old Author Two"))));
    }
}
