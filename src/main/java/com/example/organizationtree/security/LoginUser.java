package com.example.organizationtree.security;

public record LoginUser(
    Long userId,
    String username,
    Long bankId
) {
}
