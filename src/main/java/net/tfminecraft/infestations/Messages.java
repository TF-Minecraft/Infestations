package net.tfminecraft.infestations;

import java.util.Arrays;

import org.bukkit.command.CommandSender;
import org.bukkit.plugin.Plugin;

import net.tfminecraft.tlibs.feedback.Arg;
import net.tfminecraft.tlibs.feedback.Message;
import net.tfminecraft.tlibs.feedback.MessageType;
import net.tfminecraft.tlibs.feedback.PluginMessages;

/**
 * Player-facing strings from messages.yml.
 */
public final class Messages {

    /** Files from before 0.8.0 start most texts with {prefix}. The message type brings its own prefix now. */
    private static final Arg OLD_PREFIX = Arg.text("prefix", "");

    private static PluginMessages texts;

    private Messages() {}

    public static void load(Plugin plugin) {
        texts = PluginMessages.load(plugin);
    }

    /** Reads messages.yml again. A broken file keeps the texts it had. */
    public static void reload() {
        texts.reload();
    }

    public static Message get(String key, MessageType type, Arg... args) {
        Arg[] all = Arrays.copyOf(args, args.length + 1);
        all[args.length] = OLD_PREFIX;
        return texts.get(key, type, all);
    }

    public static void send(CommandSender to, String key, MessageType type, Arg... args) {
        get(key, type, args).send(to);
    }
}
