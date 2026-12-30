package com.expensetracker.ui.utils;

import java.io.IOException;

/** The backend was reached but refused the request. The message can be shown to the user. */
public class ApiException extends IOException {

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public boolean isNotFound() {
        return status == 404;
    }
}
