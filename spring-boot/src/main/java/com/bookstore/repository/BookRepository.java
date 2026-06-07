package com.bookstore.repository;

import com.bookstore.entity.Book;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookRepository extends JpaRepository<Book, String> {

    
    List<Book> findByTitle(String title);
    
    @Query("SELECT DISTINCT b FROM Book b JOIN b.authors a WHERE a.name = :authorName")
    List<Book> findByAuthorName(@Param("authorName") String authorName);

    @Query("SELECT DISTINCT b FROM Book b JOIN b.authors a WHERE b.title = :title AND a.name = :authorName")
    List<Book> findByTitleAndAuthorName(@Param("title") String title, @Param("authorName") String authorName);
}
