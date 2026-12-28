package com.saad.creditservice.repository;

import com.saad.creditservice.entities.DiscordLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface DiscordLinkCodeRepository extends JpaRepository<DiscordLinkCode, String> {

    /** Single atomic statement: only one concurrent caller can consume a valid unused code. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update DiscordLinkCode c
               set c.usedAt = :now
             where c.codeHash = :hash
               and c.usedAt is null
               and c.expiresAt > :now
            """)
    int consume(@Param("hash") String hash, @Param("now") Instant now);

    /** Invalidates a client's previous unused codes when a new one is generated. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update DiscordLinkCode c
               set c.usedAt = :now
             where c.customerId = :customerId
               and c.usedAt is null
            """)
    int invalidateUnusedForCustomer(@Param("customerId") String customerId, @Param("now") Instant now);
}
