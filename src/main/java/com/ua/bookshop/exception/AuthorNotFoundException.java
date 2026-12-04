package com.ua.bookshop.exception;

public class AuthorNotFoundException extends RuntimeException {
    public AuthorNotFoundException(Long id) {
        super("Автора з id=" + id + " не знайдено");
    }
}
