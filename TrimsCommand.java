package eu.codexe.trimssmp;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class TrimsCommand implements CommandExecutor, TabCompleter {
    private final TrimsSMP plugin;

    public TrimsCommand(TrimsSMP plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (a.length == 0) {
            if (!(s instanceof Player p)) { s.sendMessage("Players only."); return true; }
            if (!p.hasPermission("trimssmp.use")) { plugin.msg(p, plugin.msgRaw("no-permission")); return true; }
            new TrimsGui(plugin).open(p);
            return true;
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "inspect" -> { if (need(s)) inspect(s, a); }
            case "set" -> { if (need(s)) setTrim(s, a); }
            case "reroll" -> { if (need(s)) reroll(s, a); }
            case "reload" -> { if (need(s)) reload(s); }
            case "reset" -> { if (need(s)) reset(s, a); }
            case "give" -> { if (need(s)) give(s, a); }
            default -> s.sendMessage("Usage: /trims [inspect|set|reroll|reload|reset|give]");
        }
        return true;
    }

    private boolean need(CommandSender s) {
        if (s.hasPermission("trimssmp.admin")) return true;
        if (s instanceof Player p) plugin.msg(p, plugin.msgRaw("no-permission"));
        else s.sendMessage("No permission.");
        return false;
    }

    private void inspect(CommandSender s, String[] a) {
        if (a.length < 2) { s.sendMessage("Usage: /trims inspect <player>"); return; }
        Player target = Bukkit.getPlayerExact(a[1]);
        PlayerData d = target == null ? null : plugin.data().get(target.getUniqueId());
        if (d == null) { s.sendMessage(plugin.msgRaw("player-not-found")); return; }
        s.sendMessage(plugin.msgRaw("inspect-header").replace("%player%", target.getName()));
        s.sendMessage(plugin.msgRaw("inspect-line")
                .replace("%trim%", d.trim().display())
                .replace("%rarity%", plugin.trimRarity(d.trim()).name())
                .replace("%kills%", String.valueOf(d.kills())));
    }

    private void setTrim(CommandSender s, String[] a) {
        if (a.length < 3) { s.sendMessage("Usage: /trims set <player> <trim>"); return; }
        Player target = Bukkit.getPlayerExact(a[1]);
        PlayerData d = target == null ? null : plugin.data().get(target.getUniqueId());
        TrimType t = TrimType.parse(a[2]);
        if (d == null) { s.sendMessage(plugin.msgRaw("player-not-found")); return; }
        if (t == null) { s.sendMessage(plugin.msgRaw("unknown-trim").replace("%list%", trimList())); return; }
        d.setTrim(t);
        plugin.data().saveAsync();
        s.sendMessage(plugin.msgRaw("set-ok").replace("%player%", target.getName()).replace("%trim%", t.display()));
    }

    private void reroll(CommandSender s, String[] a) {
        if (a.length < 2) { s.sendMessage("Usage: /trims reroll <player>"); return; }
        Player target = Bukkit.getPlayerExact(a[1]);
        PlayerData d = target == null ? null : plugin.data().get(target.getUniqueId());
        if (d == null) { s.sendMessage(plugin.msgRaw("player-not-found")); return; }
        TrimType t = plugin.rollTrim();
        d.setTrim(t);
        plugin.data().saveAsync();
        s.sendMessage(plugin.msgRaw("reroll-ok").replace("%player%", target.getName()).replace("%trim%", t.display()));
        plugin.msg(target, plugin.msgRaw("assigned")
                .replace("%trim%", t.display())
                .replace("%rarity%", plugin.trimRarity(t).name()));
    }

    private void reload(CommandSender s) {
        plugin.reloadConfig();
        plugin.loadSettings();
        s.sendMessage(plugin.msgRaw("reload-ok"));
    }

    private void reset(CommandSender s, String[] a) {
        if (a.length < 2) { s.sendMessage("Usage: /trims reset <player>"); return; }
        Player target = Bukkit.getPlayerExact(a[1]);
        PlayerData d = target == null ? null : plugin.data().get(target.getUniqueId());
        if (d == null) { s.sendMessage(plugin.msgRaw("player-not-found")); return; }
        d.setKills(0);
        plugin.armor().apply(target, 0);
        plugin.data().saveAsync();
        s.sendMessage(plugin.msgRaw("reset-ok").replace("%player%", target.getName()));
    }

    private void give(CommandSender s, String[] a) {
        if (a.length < 3) { s.sendMessage("Usage: /trims give <player> <item>"); return; }
        Player target = Bukkit.getPlayerExact(a[1]);
        if (target == null) { s.sendMessage(plugin.msgRaw("player-not-found")); return; }
        Material mat = switch (a[2].toLowerCase(Locale.ROOT)) {
            case "netherite" -> Material.NETHERITE_CHESTPLATE;
            case "diamond" -> Material.DIAMOND_CHESTPLATE;
            case "iron" -> Material.IRON_CHESTPLATE;
            case "gold" -> Material.GOLDEN_CHESTPLATE;
            case "chainmail" -> Material.CHAINMAIL_CHESTPLATE;
            case "leather" -> Material.LEATHER_CHESTPLATE;
            default -> null;
        };
        if (mat == null) { s.sendMessage(plugin.msgRaw("unknown-item")); return; }
        // Give item only: no trim / ability duplication. Armor is re-applied by ArmorManager on use.
        target.getInventory().addItem(new ItemStack(mat));
        s.sendMessage(plugin.msgRaw("give-ok").replace("%player%", target.getName()).replace("%item%", a[2].toLowerCase(Locale.ROOT)));
    }

    private String trimList() {
        List<String> names = new ArrayList<>();
        for (TrimType t : TrimType.values()) names.add(t.name().toLowerCase(Locale.ROOT));
        return String.join(", ", names);
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        if (a.length == 1) return filter(Arrays.asList("inspect", "set", "reroll", "reload", "reset", "give"), a[0]);
        if (a.length == 2 && !a[0].equalsIgnoreCase("reload")) {
            return filter(Bukkit.getOnlinePlayers().stream().map(Player::getName).toList(), a[1]);
        }
        if (a.length == 3 && a[0].equalsIgnoreCase("set")) {
            return filter(Arrays.stream(TrimType.values()).map(t -> t.name().toLowerCase(Locale.ROOT)).toList(), a[2]);
        }
        if (a.length == 3 && a[0].equalsIgnoreCase("give")) {
            return filter(Arrays.asList("netherite", "diamond", "iron", "gold", "chainmail", "leather"), a[2]);
        }
        return List.of();
    }

    private List<String> filter(List<String> opts, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return opts.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(p)).toList();
    }
}