package com.financetracker.errors;

public class IllegalCategoryArgumentException extends Exception {
    public IllegalCategoryArgumentException() {
        super("Category argument doesn't match a category id.");
    }
}
