package com.fitness.userservice.dto;

import java.util.UUID;

public record LoginResponse(
        UUID userId,
        String email,
        String firstName,
        String lastName,
        String accessToken,
        String refreshToken,
        long expiresIn
) { }