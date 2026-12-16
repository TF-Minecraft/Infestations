package net.tfminecraft.infestations.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import net.tfminecraft.infestations.Infestations;
import net.tfminecraft.infestations.Messages;
import net.tfminecraft.infestations.infestation.Infestation;
import net.tfminecraft.infestations.infestation.LurePhase;
import net.tfminecraft.infestations.infestation.Severity;
import net.tfminecraft.infestations.loader.GroupLoader;
import net.tfminecraft.infestations.utils.Provinces;
import net.tfminecraft.simplefactions.SimpleFactions;
import net.tfminecraft.tlibs.feedback.Arg;
import net.tfminecraft.tlibs.feedback.MessageType;

public final class CommandManager implements CommandExecutor, TabCompleter {

    public static final String CMD = "infestation";

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("lure")) {
            return handleLure(sender, args);
        }
        if (args.length == 0) {
            if (!sender.hasPermission("infestations.admin")
                    && !sender.hasPermission("infestations.admin.reload")) {
                Messages.send(sender, "no-permission", MessageType.ERROR);
                return true;
            }
            Messages.send(sender, "usage", MessageType.STAFF);
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("infestations.admin.reload")) {
                Messages.send(sender, "no-permission", MessageType.ERROR);
                return true;
            }
            boolean ok = Infestations.plugin.reloadAll();
            Messages.send(sender, ok ? "reload-ok" : "reload-fail", MessageType.STAFF);
            return true;
        }
        if (!sender.hasPermission("infestations.admin")) {
            Messages.send(sender, "no-permission", MessageType.ERROR);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "set" -> handleSet(sender, args);
            case "clear" -> handleClear(sender, args);
            case "list" -> handleList(sender);
            default -> Messages.send(sender, "unknown-subcommand", MessageType.STAFF);
        }
        return true;
    }

    private boolean handleLure(CommandSender sender, String[] args) {
        if (args.length != 1 || !args[0].equalsIgnoreCase("leave")) {
            Messages.send(sender, "lure-usage", MessageType.USAGE);
            return true;
        }
        if (!(sender instanceof Player player)) {
            Messages.send(sender, "player-only", MessageType.STAFF);
            return true;
        }
        if (!Infestations.plugin.getInfestationManager().leaveLure(player)) {
            Messages.send(player, "lure-not-in", MessageType.ERROR);
        }
        return true;
    }

    private void handleSet(CommandSender sender, String[] args) {
        if (args.length < 4) {
            Messages.send(sender, "usage", MessageType.STAFF);
            return;
        }
        Integer provinceId = resolveProvince(sender, args[1]);
        if (provinceId == null) {
            return;
        }
        if (!Provinces.validLand(provinceId)) {
            Messages.send(sender, provinceId > 0 && Provinces.skipTerrain(provinceId) ? "skip-terrain" : "unknown-province",
                    MessageType.STAFF);
            return;
        }
        if (GroupLoader.get(args[2]) == null) {
            Messages.send(sender, "unknown-group", MessageType.STAFF, Arg.text("group", args[2]));
            return;
        }
        if (!GroupLoader.allowsTerrain(args[2], provinceId)) {
            Messages.send(sender, "wrong-terrain", MessageType.STAFF,
                    Arg.trusted("group", GroupLoader.displayName(args[2])),
                    Arg.text("terrains", GroupLoader.terrainList(args[2])));
            return;
        }
        Severity severity = Severity.fromString(args[3]);
        if (severity == null) {
            Messages.send(sender, "unknown-severity", MessageType.STAFF, Arg.text("severity", args[3]));
            return;
        }
        var manager = Infestations.plugin.getInfestationManager();
        if (manager.get(provinceId) != null) {
            Messages.send(sender, "already-infested", MessageType.STAFF, Arg.text("id", provinceId));
            return;
        }
        manager.set(provinceId, args[2].toLowerCase(Locale.ROOT), severity);
        Messages.send(sender, "set-ok", MessageType.STAFF,
                Arg.text("id", provinceId),
                Arg.trusted("group", GroupLoader.displayName(args[2])),
                Arg.text("severity", severity.display()));
    }

    private void handleClear(CommandSender sender, String[] args) {
        if (args.length < 2) {
            Messages.send(sender, "usage", MessageType.STAFF);
            return;
        }
        Integer provinceId = resolveProvince(sender, args[1]);
        if (provinceId == null) {
            return;
        }
        var manager = Infestations.plugin.getInfestationManager();
        if (manager.get(provinceId) == null) {
            Messages.send(sender, "not-infested", MessageType.STAFF, Arg.text("id", provinceId));
            return;
        }
        manager.clear(provinceId, false);
        Messages.send(sender, "clear-ok", MessageType.STAFF, Arg.text("id", provinceId));
    }

    private void handleList(CommandSender sender) {
        var all = Infestations.plugin.getInfestationManager().all();
        if (!all.iterator().hasNext()) {
            Messages.send(sender, "list-empty", MessageType.STAFF);
            return;
        }
        for (Infestation infestation : all) {
            Arg lure = infestation.getPhase() != LurePhase.NONE
                    ? Arg.component("lure", Messages.get("list-lure-suffix", MessageType.LIST).component())
                    : Arg.text("lure", "");
            Messages.send(sender, "list-line", MessageType.LIST,
                    Arg.text("id", infestation.getProvinceId()),
                    Arg.trusted("group", GroupLoader.displayName(infestation.getGroupId())),
                    Arg.text("severity", infestation.getSeverity().display()),
                    lure);
        }
    }

    private Integer resolveProvince(CommandSender sender, String token) {
        if ("here".equalsIgnoreCase(token)) {
            if (!(sender instanceof Player player)) {
                Messages.send(sender, "player-only", MessageType.STAFF);
                return null;
            }
            int id = Provinces.at(player);
            if (!Provinces.validLand(id)) {
                Messages.send(sender, id > 0 && Provinces.skipTerrain(id) ? "skip-terrain" : "unknown-province",
                    MessageType.STAFF);
                return null;
            }
            return id;
        }
        try {
            return Integer.parseInt(token);
        } catch (NumberFormatException ex) {
            Messages.send(sender, "unknown-province", MessageType.STAFF);
            return null;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (command.getName().equalsIgnoreCase("lure")) {
            if (args.length == 1) {
                return prefix(List.of("leave"), args[0]);
            }
            return List.of();
        }
        if (args.length == 1) {
            List<String> options = new ArrayList<>();
            if (sender.hasPermission("infestations.admin.reload")) {
                options.add("reload");
            }
            if (sender.hasPermission("infestations.admin")) {
                options.add("set");
                options.add("clear");
                options.add("list");
            }
            return prefix(options, args[0]);
        }
        if (!sender.hasPermission("infestations.admin")) {
            return List.of();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("clear"))) {
            List<String> options = new ArrayList<>();
            var manager = Infestations.plugin.getInfestationManager();
            if (args[0].equalsIgnoreCase("clear")) {
                manager.all().forEach(infestation -> options.add(String.valueOf(infestation.getProvinceId())));
            } else {
                var sf = SimpleFactions.getInstance();
                if (sf != null && sf.getProvinceManager() != null) {
                    sf.getProvinceManager().getProvinces().stream()
                            .filter(province -> Provinces.validLand(province.getId()) && manager.get(province.getId()) == null)
                            .forEach(province -> options.add(String.valueOf(province.getId())));
                }
            }
            Integer province = completionProvince(sender, "here");
            if (province != null && Provinces.validLand(province)
                    && (args[0].equalsIgnoreCase("clear")
                            ? manager.get(province) != null : manager.get(province) == null)) {
                options.add("here");
            }
            return prefix(options, args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("set")) {
            Integer province = completionProvince(sender, args[1]);
            if (province == null || !Provinces.validLand(province)
                    || Infestations.plugin.getInfestationManager().get(province) != null) return List.of();
            return prefix(GroupLoader.groupIds().stream()
                    .filter(group -> GroupLoader.allowsTerrain(group, province)).toList(), args[2]);
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("set")) {
            return prefix(Arrays.stream(Severity.values()).map(Severity::id).collect(Collectors.toList()), args[3]);
        }
        return List.of();
    }

    private static Integer completionProvince(CommandSender sender, String token) {
        if ("here".equalsIgnoreCase(token)) {
            return sender instanceof Player player ? Provinces.at(player) : null;
        }
        try {
            return Integer.valueOf(token);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static List<String> prefix(List<String> options, String typed) {
        String t = typed.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String o : options) {
            if (o.toLowerCase(Locale.ROOT).startsWith(t)) {
                out.add(o);
            }
        }
        return out;
    }
}
