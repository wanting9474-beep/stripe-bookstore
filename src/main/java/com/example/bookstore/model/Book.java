package com.example.bookstore.model;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class Book {
    private final String title;
    private Long amount;
}
