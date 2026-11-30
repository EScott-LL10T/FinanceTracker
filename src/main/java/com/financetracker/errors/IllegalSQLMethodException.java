package com.financetracker.errors;

public class IllegalSQLMethodException extends Exception {
    public IllegalSQLMethodException(String methodName) {
        super("SQL error occurred in method " + methodName + ".");
    }

    public IllegalSQLMethodException(String methodName, Throwable cause) {
        super("SQL error occurred in method " + methodName + ".", cause);
    }
}
