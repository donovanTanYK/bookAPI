CREATE DATABASE IF NOT EXISTS bookstore_db;
USE bookstore_db;

-- Books table
CREATE TABLE IF NOT EXISTS books (
    isbn        VARCHAR(50)     NOT NULL PRIMARY KEY,
    title       VARCHAR(255)    NOT NULL,
    year        INT             NOT NULL,
    price       DOUBLE          NOT NULL,
    genre       VARCHAR(100)    NOT NULL
);

-- Authors table
CREATE TABLE IF NOT EXISTS authors (
    id          BIGINT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(255)    NOT NULL,
    birthday    DATE            NOT NULL,
    book_isbn   VARCHAR(50)     NOT NULL,
    CONSTRAINT fk_author_book FOREIGN KEY (book_isbn) REFERENCES books(isbn) ON DELETE CASCADE
);

-- Users table (for authentication)
CREATE TABLE IF NOT EXISTS users (
    id          BIGINT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(100)    NOT NULL UNIQUE,
    password    VARCHAR(255)    NOT NULL,
    role        VARCHAR(50)     NOT NULL    -- ROLE_USER or ROLE_ADMIN
);
