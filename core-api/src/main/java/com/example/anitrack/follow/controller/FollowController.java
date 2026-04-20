package com.example.anitrack.follow.controller;

import com.example.anitrack.follow.dto.CreateFollowRequest;
import com.example.anitrack.follow.dto.FollowResponse;
import com.example.anitrack.follow.dto.UpdateFollowRequest;
import com.example.anitrack.follow.service.FollowService;
import com.example.anitrack.infrastructure.security.JwtPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/follows")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @PostMapping
    public ResponseEntity<FollowResponse> follow(@AuthenticationPrincipal JwtPrincipal principal,
                                                 @Valid @RequestBody CreateFollowRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(followService.follow(principal.userId(), request));
    }

    @PatchMapping("/{id}")
    public FollowResponse update(@AuthenticationPrincipal JwtPrincipal principal,
                                 @PathVariable UUID id,
                                 @Valid @RequestBody UpdateFollowRequest request) {
        return followService.updateStatus(principal.userId(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unfollow(@AuthenticationPrincipal JwtPrincipal principal, @PathVariable UUID id) {
        followService.unfollow(principal.userId(), id);
    }

    @GetMapping
    public Page<FollowResponse> list(@AuthenticationPrincipal JwtPrincipal principal, Pageable pageable) {
        return followService.list(principal.userId(), pageable);
    }
}
