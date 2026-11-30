package com.financetracker.errors;

public class IllegalRoleArgumentException extends Exception {
    public IllegalRoleArgumentException() {
        super("Role argument doesn't match a role id.");
    }
}
