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
@Table(name = "discord_link")
@Getter @Setter @NoArgsConstructor
public class DiscordLink {

    /** Keycloak user id (the "sub" claim). One client has at most one Discord account. */
    @Id
    @Column(nullable = false, updatable = false)
    private String customerId;

    /** One Discord account maps to at most one client. */
    @Column(nullable = false, unique = true, updatable = false)
    private String discordUserId;

    @Column(nullable = false, updatable = false)
    private Instant linkedAt;

    public DiscordLink(String customerId, String discordUserId, Instant linkedAt) {
        this.customerId = customerId;
        this.discordUserId = discordUserId;
        this.linkedAt = linkedAt;
    }
}
