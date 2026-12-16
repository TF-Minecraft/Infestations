package net.tfminecraft.infestations;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.logging.Logger;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import net.tfminecraft.tlibs.feedback.Arg;
import net.tfminecraft.tlibs.feedback.Channel;
import net.tfminecraft.tlibs.feedback.MessageType;
import net.tfminecraft.tlibs.feedback.SentMessages;

class MessagesTest {
    @TempDir Path directory;
    private InfestationsTestState state;
    private final Infestations plugin = mock(Infestations.class);
    private final Player player = mock(Player.class);

    @BeforeEach void setup() throws Exception {
        state = new InfestationsTestState();
        when(plugin.getName()).thenReturn("Infestations");
        when(plugin.getLogger()).thenReturn(mock(Logger.class));
        when(plugin.getDataFolder()).thenReturn(directory.toFile());
        when(plugin.getResource(anyString())).thenAnswer(
                call -> Infestations.class.getResourceAsStream("/" + call.getArgument(0)));
    }

    @AfterEach void teardown() throws Exception { state.close(); }

    @Test void shippedTextsUseTheirChannelsAndKeepCommandHelpReadable() {
        Messages.load(plugin);
        try (SentMessages sent = SentMessages.record()) {
            Messages.send(player, "no-infestation-here", MessageType.DENIED);
            sent.assertSent(player, MessageType.DENIED, "No infestation here | The lure does nothing");
        }
        assertEquals(Set.of(Channel.ACTION_BAR), Messages.get("no-infestation-here", MessageType.DENIED).channels());
        assertEquals("Lure activating in 12s | Leave or right-click it to join",
                Messages.get("lure-activating-bar", MessageType.PROGRESS, Arg.text("seconds", 12)).plain());
        assertEquals("/infestation <reload|set|clear|list>", Messages.get("usage", MessageType.STAFF).plain());
    }

    /** The file servers had before 0.8.0: every text spelled out, a few newer keys missing. */
    @Test void fullFileFromAnOlderReleaseKeepsWorking() throws Exception {
        try (InputStream old = getClass().getResourceAsStream("/messages-before-0.8.0.yml")) {
            Files.copy(old, directory.resolve("messages.yml"));
        }
        Messages.load(plugin);
        assertEquals("Run /lure leave to stop taking damage.",
                Messages.get("lure-outside-bar", MessageType.PROGRESS).plain());
        assertEquals("A lure is already placed in this province.",
                Messages.get("lure-already", MessageType.ERROR).plain());
        assertEquals("Province 7 has no infestation.",
                Messages.get("not-infested", MessageType.STAFF, Arg.text("id", 7)).plain());
        assertEquals("You already died in or left this lure. You cannot rejoin it.",
                Messages.get("lure-spent", MessageType.ERROR).plain());
        assertEquals("Bog can only infest: bog", Messages.get("wrong-terrain", MessageType.STAFF,
                Arg.trusted("group", "Bog"), Arg.text("terrains", "bog")).plain());
    }

    @Test void reloadAppliesChangesAndABrokenFileKeepsTheLastOnes() throws Exception {
        Messages.load(plugin);
        Files.writeString(directory.resolve("messages.yml"), "lure-left: 'Gone.'\n");
        Messages.reload();
        assertEquals("Gone.", Messages.get("lure-left", MessageType.INFO).plain());
        Files.writeString(directory.resolve("messages.yml"), "lure-left: [bad");
        Messages.reload();
        assertEquals("Gone.", Messages.get("lure-left", MessageType.INFO).plain());
    }
}
