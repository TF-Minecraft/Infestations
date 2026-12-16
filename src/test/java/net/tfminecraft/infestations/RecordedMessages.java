package net.tfminecraft.infestations;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.bukkit.command.CommandSender;
import org.mockito.invocation.InvocationOnMock;

import net.tfminecraft.tlibs.feedback.Arg;
import net.tfminecraft.tlibs.feedback.Message;
import net.tfminecraft.tlibs.feedback.MessageType;
import net.tfminecraft.tlibs.feedback.PluginMessages;

/**
 * Answers for a mocked {@link Messages}: a sent message reaches the receiver as its key, so tests do not depend on
 * wording. Each one is also built from the shipped file, and fails when it is missing or a placeholder stays empty.
 */
public final class RecordedMessages {
    private static final PluginMessages SHIPPED = PluginMessages.bundled(Infestations.class);

    private RecordedMessages() {}

    public static Object answer(InvocationOnMock call) {
        Object[] raw = call.getRawArguments();
        boolean send = call.getMethod().getName().equals("send");
        int first = send ? 1 : 0;
        String key = (String) raw[first];
        Message message = SHIPPED.get(key, (MessageType) raw[first + 1], (Arg[]) raw[first + 2]);
        assertFalse(message.isEmpty(), key);
        assertFalse(message.plain().contains("{"), message.plain());
        if (send) {
            ((CommandSender) raw[0]).sendMessage(key);
        }
        return send ? null : message;
    }
}
