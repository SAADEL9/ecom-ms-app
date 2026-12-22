package com.saad.ebankbot.discord;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DiscordLinkStoreTest {

    @Test
    void persistsReloadsAndRemovesLinks(@TempDir Path dir) {
        String file = dir.resolve("links.properties").toString();
        DiscordLinkStore store = new DiscordLinkStore(file);
        store.put("123", new DiscordLinkStore.LinkedAccount("sub-1", "alice", List.of("CLIENT", "CONSEILLER")));

        DiscordLinkStore reloaded = new DiscordLinkStore(file);
        assertEquals("sub-1", reloaded.get("123").customerId());
        assertEquals("alice", reloaded.get("123").username());
        assertEquals(List.of("CLIENT", "CONSEILLER"), reloaded.get("123").roles());

        reloaded.remove("123");
        assertNull(new DiscordLinkStore(file).get("123"));
    }
}
