package com.saad.creditservice.service;

import com.saad.creditservice.dto.DiscordLinkCodeResponse;
import com.saad.creditservice.dto.DiscordLinkResponse;
import com.saad.creditservice.dto.DiscordLinkStatus;
import com.saad.creditservice.entities.DiscordLink;
import com.saad.creditservice.entities.DiscordLinkCode;
import com.saad.creditservice.repository.DiscordLinkCodeRepository;
import com.saad.creditservice.repository.DiscordLinkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class DiscordLinkService {

    static final Duration CODE_TTL = Duration.ofMinutes(5);
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 16;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final DiscordLinkRepository links;
    private final DiscordLinkCodeRepository codes;
    private final FailedAttemptLimiter limiter;

    @Transactional
    public DiscordLinkCodeResponse createCode(String customerId) {
        if (links.existsById(customerId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Account already linked to a Discord account; unlink first");
        }
        Instant now = Instant.now();
        codes.invalidateUnusedForCustomer(customerId, now);
        String rawCode = randomCode();
        DiscordLinkCode code = new DiscordLinkCode(sha256(rawCode), customerId, now.plus(CODE_TTL), now);
        codes.save(code);
        return new DiscordLinkCodeResponse(rawCode, code.getExpiresAt());
    }

    @Transactional
    public DiscordLinkResponse link(String rawCode, String discordUserId) {
        Instant now = Instant.now();
        limiter.checkAllowed(discordUserId, now);
        if (rawCode == null || rawCode.isBlank()) {
            throw fail(discordUserId, now, HttpStatus.BAD_REQUEST, "Invalid link code");
        }

        String hash = sha256(normalize(rawCode));
        DiscordLinkCode code = codes.findById(hash)
                .orElseThrow(() -> fail(discordUserId, now, HttpStatus.BAD_REQUEST, "Invalid link code"));
        if (code.getUsedAt() != null) {
            throw fail(discordUserId, now, HttpStatus.CONFLICT, "Link code already used");
        }
        if (!code.getExpiresAt().isAfter(now)) {
            throw fail(discordUserId, now, HttpStatus.GONE, "Link code expired");
        }
        if (links.existsById(code.getCustomerId())) {
            throw fail(discordUserId, now, HttpStatus.CONFLICT, "Client account already linked");
        }
        if (links.findByDiscordUserId(discordUserId).isPresent()) {
            throw fail(discordUserId, now, HttpStatus.CONFLICT, "Discord account already linked");
        }

        if (codes.consume(hash, now) != 1) {
            throw fail(discordUserId, now, HttpStatus.CONFLICT, "Link code already used or expired");
        }

        DiscordLink link = new DiscordLink(code.getCustomerId(), discordUserId, now);
        try {
            links.saveAndFlush(link);
        } catch (DataIntegrityViolationException e) {
            throw fail(discordUserId, now, HttpStatus.CONFLICT, "Account already linked");
        }
        limiter.reset(discordUserId);
        return new DiscordLinkResponse(link.getCustomerId(), link.getDiscordUserId(), link.getLinkedAt());
    }

    public Optional<DiscordLinkStatus> status(String customerId) {
        return links.findById(customerId)
                .map(link -> new DiscordLinkStatus(true, link.getDiscordUserId()));
    }

    public Optional<String> lookup(String discordUserId) {
        return links.findByDiscordUserId(discordUserId).map(DiscordLink::getCustomerId);
    }

    @Transactional
    public void unlink(String customerId) {
        if (links.existsById(customerId)) {
            links.deleteById(customerId);
        }
    }

    private ResponseStatusException fail(String discordUserId, Instant now, HttpStatus status, String reason) {
        limiter.recordFailure(discordUserId, now);
        return new ResponseStatusException(status, reason);
    }

    private static String normalize(String rawCode) {
        return rawCode.trim().toUpperCase(Locale.ROOT);
    }

    private static String randomCode() {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
        }
        return sb.toString();
    }

    static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
