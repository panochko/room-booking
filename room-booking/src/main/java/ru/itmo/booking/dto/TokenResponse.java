package ru.itmo.booking.dto;

public record TokenResponse(String token, long expiresInSeconds) {
}
