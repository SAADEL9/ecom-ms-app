package com.saad.creditservice.repository;

import com.saad.creditservice.entities.DiscordLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DiscordLinkRepository extends JpaRepository<DiscordLink, String> {
    Optional<DiscordLink> findByDiscordUserId(String discordUserId);
}
