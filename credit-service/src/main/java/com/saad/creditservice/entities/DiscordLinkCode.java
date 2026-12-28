package com.saad.creditservice.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "discord_link_code")
@Getter @Setter @NoArgsConstructor
public class DiscordLinkCode {

    /** SHA-256 hex of the raw code. The raw code is never stored. */
    @Id
    @Column(length = 64, nullable = false, updatable = false)
    private String codeHash;

    @Column(nullable = false, updatable = false)
    private String customerId;

    @Column(nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant usedAt;

    public DiscordLinkCode(String codeHash, String customerId, Instant expiresAt, Instant createdAt) {
        this.codeHash = codeHash;
        this.customerId = customerId;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
    }
}
