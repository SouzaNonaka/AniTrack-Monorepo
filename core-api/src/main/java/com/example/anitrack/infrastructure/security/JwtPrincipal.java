package com.example.anitrack.infrastructure.security;

import java.util.UUID;

public record JwtPrincipal(UUID userId, String email, String roles) {
}
