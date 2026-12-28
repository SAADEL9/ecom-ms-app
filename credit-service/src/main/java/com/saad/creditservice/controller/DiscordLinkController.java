package com.saad.creditservice.controller;

import com.saad.creditservice.dto.*;
import com.saad.creditservice.service.DiscordLinkService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/discord")
@RequiredArgsConstructor
public class DiscordLinkController {

    private final DiscordLinkService service;

    @PostMapping("/link-code")
    @PreAuthorize("hasRole('CLIENT')")
    public DiscordLinkCodeResponse linkCode(@AuthenticationPrincipal Jwt jwt) {
        return service.createCode(jwt.getSubject());
    }

    @PostMapping("/link")
    @PreAuthorize("hasRole('BOT')")
    public DiscordLinkResponse link(@Valid @RequestBody DiscordLinkRequest request) {
        return service.link(request.code(), request.discordUserId());
    }

    @GetMapping("/link/{discordUserId}")
    @PreAuthorize("hasRole('BOT')")
    public DiscordLinkLookup lookup(@PathVariable String discordUserId) {
        return service.lookup(discordUserId)
                .map(DiscordLinkLookup::new)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Discord account not linked"));
    }

    @GetMapping("/link")
    @PreAuthorize("hasRole('CLIENT')")
    public DiscordLinkStatus status(@AuthenticationPrincipal Jwt jwt) {
        return service.status(jwt.getSubject()).orElse(new DiscordLinkStatus(false, null));
    }

    @DeleteMapping("/link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('CLIENT')")
    public void unlink(@AuthenticationPrincipal Jwt jwt) {
        service.unlink(jwt.getSubject());
    }
}
