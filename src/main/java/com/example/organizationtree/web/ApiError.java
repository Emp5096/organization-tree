package com.example.organizationtree.web;

import java.time.Instant;

public record ApiError(
    int code,
    String message,
    Instant timestamp
) {
}
