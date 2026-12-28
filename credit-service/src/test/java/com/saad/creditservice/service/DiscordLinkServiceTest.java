package com.saad.creditservice.service;

import com.saad.creditservice.dto.DiscordLinkCodeResponse;
import com.saad.creditservice.dto.DiscordLinkResponse;
import com.saad.creditservice.entities.DiscordLink;
import com.saad.creditservice.entities.DiscordLinkCode;
import com.saad.creditservice.repository.DiscordLinkCodeRepository;
import com.saad.creditservice.repository.DiscordLinkRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class DiscordLinkServiceTest {

    private static final String SUB = "sub-1";
    private static final String DISCORD_ID = "123456789012345678";

    private final DiscordLinkRepository links = mock(DiscordLinkRepository.class);
    private final DiscordLinkCodeRepository codes = mock(DiscordLinkCodeRepository.class);
    private final FailedAttemptLimiter limiter = new FailedAttemptLimiter();
    private final DiscordLinkService service = new DiscordLinkService(links, codes, limiter);

    @BeforeEach
    void defaultMocks() {
        when(links.existsById(anyString())).thenReturn(false);
        when(links.findByDiscordUserId(anyString())).thenReturn(Optional.empty());
        when(codes.invalidateUnusedForCustomer(anyString(), any())).thenReturn(0);
        when(codes.consume(anyString(), any())).thenReturn(1);
        when(links.saveAndFlush(any(DiscordLink.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createCodeReturnsRawCodeAndStoresOnlyItsHash() {
        when(codes.save(any(DiscordLinkCode.class))).thenAnswer(inv -> inv.getArgument(0));

        DiscordLinkCodeResponse response = service.createCode(SUB);

        assertNotNull(response.code());
        assertTrue(response.code().matches("[A-Z2-9]{16}"));
        Instant expectedExpiry = Instant.now().plus(Duration.ofMinutes(5));
        assertTrue(response.expiresAt().isAfter(expectedExpiry.minusSeconds(5)));
        assertTrue(response.expiresAt().isBefore(expectedExpiry.plusSeconds(5)));

        ArgumentCaptor<DiscordLinkCode> saved = ArgumentCaptor.forClass(DiscordLinkCode.class);
        verify(codes).save(saved.capture());
        assertEquals(DiscordLinkService.sha256(response.code()), saved.getValue().getCodeHash());
        assertNotEquals(response.code(), saved.getValue().getCodeHash());
        assertEquals(SUB, saved.getValue().getCustomerId());
        assertNull(saved.getValue().getUsedAt());
        assertEquals(response.expiresAt(), saved.getValue().getExpiresAt());
        verify(codes).invalidateUnusedForCustomer(eq(SUB), any());
    }

    @Test
    void validCodeLinksClientAndDiscordUser() {
        String raw = "abcde2345fghj6789";
        DiscordLinkCode code = validCode(SUB, raw);
        when(codes.findById(DiscordLinkService.sha256(raw.toUpperCase()))).thenReturn(Optional.of(code));

        DiscordLinkResponse response = service.link("  " + raw + " ", DISCORD_ID);

        assertEquals(SUB, response.customerId());
        assertEquals(DISCORD_ID, response.discordUserId());
        assertNotNull(response.linkedAt());
        verify(codes).consume(eq(DiscordLinkService.sha256(raw.toUpperCase())), any());
        ArgumentCaptor<DiscordLink> saved = ArgumentCaptor.forClass(DiscordLink.class);
        verify(links).saveAndFlush(saved.capture());
        assertEquals(SUB, saved.getValue().getCustomerId());
        assertEquals(DISCORD_ID, saved.getValue().getDiscordUserId());
    }

    @Test
    void expiredCodeIsRejectedAndNotConsumed() {
        DiscordLinkCode code = new DiscordLinkCode(
                DiscordLinkService.sha256("EXPIREDCODE23456"), SUB, Instant.now().minusSeconds(1), Instant.now().minusSeconds(300));
        when(codes.findById(DiscordLinkService.sha256("EXPIREDCODE23456"))).thenReturn(Optional.of(code));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.link("EXPIREDCODE23456", DISCORD_ID));

        assertEquals(HttpStatus.GONE, ex.getStatusCode());
        verify(codes, never()).consume(anyString(), any());
        verify(links, never()).saveAndFlush(any());
    }

    @Test
    void reusedCodeIsRejected() {
        DiscordLinkCode code = validCode(SUB, "REUSEDCODE234567");
        code.setUsedAt(Instant.now().minusSeconds(10));
        when(codes.findById(anyString())).thenReturn(Optional.of(code));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.link("REUSEDCODE234567", DISCORD_ID));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(codes, never()).consume(anyString(), any());
        verify(links, never()).saveAndFlush(any());
    }

    @Test
    void concurrentSecondUseIsRejectedWhenAtomicConsumeReturnsZero() {
        DiscordLinkCode code = validCode(SUB, "RACECODE23456789");
        when(codes.findById(anyString())).thenReturn(Optional.of(code));
        when(codes.consume(anyString(), any())).thenReturn(0);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.link("RACECODE23456789", DISCORD_ID));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(links, never()).saveAndFlush(any());
    }

    @Test
    void clientAlreadyLinkedIsRejectedAndCodeNotConsumed() {
        DiscordLinkCode code = validCode(SUB, "CLIENTLINKED23456");
        when(codes.findById(anyString())).thenReturn(Optional.of(code));
        when(links.existsById(SUB)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.link("CLIENTLINKED23456", DISCORD_ID));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(codes, never()).consume(anyString(), any());
        verify(links, never()).saveAndFlush(any());
    }

    @Test
    void discordAlreadyLinkedIsRejectedAndCodeNotConsumed() {
        DiscordLinkCode code = validCode(SUB, "DISCORDLINKED2345");
        when(codes.findById(anyString())).thenReturn(Optional.of(code));
        when(links.findByDiscordUserId(DISCORD_ID))
                .thenReturn(Optional.of(new DiscordLink("other-sub", DISCORD_ID, Instant.now())));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.link("DISCORDLINKED2345", DISCORD_ID));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(codes, never()).consume(anyString(), any());
        verify(links, never()).saveAndFlush(any());
    }

    @Test
    void failedAttemptsAreRateLimited() {
        when(codes.findById(anyString())).thenReturn(Optional.empty());

        for (int i = 0; i < FailedAttemptLimiter.MAX_FAILURES; i++) {
            ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                    () -> service.link("BADCODE", DISCORD_ID));
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        }

        ResponseStatusException blocked = assertThrows(ResponseStatusException.class,
                () -> service.link("BADCODE", DISCORD_ID));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, blocked.getStatusCode());
    }

    @Test
    void unlinkAndLookupDelegateToRepository() {
        DiscordLink link = new DiscordLink(SUB, DISCORD_ID, Instant.now());
        when(links.findByDiscordUserId(DISCORD_ID)).thenReturn(Optional.of(link));
        when(links.findById(SUB)).thenReturn(Optional.of(link));
        when(links.existsById(SUB)).thenReturn(true);

        assertEquals(Optional.of(SUB), service.lookup(DISCORD_ID));
        assertEquals(DISCORD_ID, service.status(SUB).orElseThrow().discordUserId());

        service.unlink(SUB);

        verify(links).deleteById(SUB);
    }

    private static DiscordLinkCode validCode(String customerId, String raw) {
        Instant now = Instant.now();
        return new DiscordLinkCode(DiscordLinkService.sha256(raw.toUpperCase()), customerId,
                now.plusSeconds(300), now);
    }
}
