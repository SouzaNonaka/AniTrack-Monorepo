package com.example.anitrack.auth.dto;

import java.util.UUID;

public record AuthResponse(String token, UUID userId, String email, String username) {
}
