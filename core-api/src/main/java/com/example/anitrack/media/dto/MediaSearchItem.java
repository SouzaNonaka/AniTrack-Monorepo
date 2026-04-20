package com.example.anitrack.media.dto;

import com.example.anitrack.contracts.enums.MediaType;

public record MediaSearchItem(Long externalMediaId, String title, MediaType mediaType, String coverImageUrl) {
}
