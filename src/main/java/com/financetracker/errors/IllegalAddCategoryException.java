package com.financetracker.errors;

public class IllegalAddCategoryException extends Exception {
    public IllegalAddCategoryException() {
        super("Failed to add category.");
    }
}
