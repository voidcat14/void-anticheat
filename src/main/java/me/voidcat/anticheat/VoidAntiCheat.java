package me.voidcat.anticheat;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerAnimationEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VoidAntiCheat extends JavaPlugin implements Listener {
    private final Map<UUID, Map<String, Integer>> violations = new ConcurrentHashMap<>();
    private final Map<UUID, ClickSample> clicks = new ConcurrentHashMap<>();
    private boolean alerts;
    private boolean verbose;

    @Override public void onEnable() {
        saveDefaultConfig();
        reloadSettings();
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("================================");
        getLogger().info(" Void Anti Cheat v" + getPluginMeta().getVersion());
        getLogger().info(" Protection systems initialized");
        getLogger().info(" Checks: movement, reach, autoclick, scaffold heuristic");
        getLogger().info("================================");
    }

    @Override public void onDisable() {
        getLogger().info("Void Anti Cheat disabled. Thanks for using VAC.");
    }

    private void reloadSettings() {
        reloadConfig();
        alerts = getConfig().getBoolean("settings.alerts", true);
        verbose = getConfig().getBoolean("settings.verbose", false);
    }

    private void flag(Player player, String check, String detail) {
        if (player.hasPermission("vac.bypass") || player.getGameMode() == GameMode.CREATIVE
                || player.getGameMode() == GameMode.SPECTATOR) return;
        int vl = violations.computeIfAbsent(player.getUniqueId(), k -> new ConcurrentHashMap<>())
                .merge(check, 1, Integer::sum);
        int threshold = getConfig().getInt("settings.max-violations-before-alert", 3);
        if (alerts && vl >= threshold) {
            String msg = ChatColor.DARK_PURPLE + "[VAC] " + ChatColor.LIGHT_PURPLE + player.getName()
                    + ChatColor.GRAY + " failed " + ChatColor.WHITE + check + ChatColor.GRAY
                    + " (VL " + vl + ") " + ChatColor.DARK_GRAY + detail;
            for (Player staff : Bukkit.getOnlinePlayers())
                if (staff.hasPermission("vac.alerts") || staff.hasPermission("vac.admin")) staff.sendMessage(msg);
        }
        if (verbose) getLogger().info(player.getName() + " / " + check + " VL=" + vl + " " + detail);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!getConfig().getBoolean("checks.movement.enabled", true)) return;
        if (event.getTo() == null || event.getFrom().getWorld() != event.getTo().getWorld()) return;
        Player p = event.getPlayer();
        if (p.isFlying() || p.isGliding() || p.isInsideVehicle() || p.isSwimming()
                || p.getAllowFlight() || p.getGameMode() != GameMode.SURVIVAL) return;
        double dx = event.getTo().getX() - event.getFrom().getX();
        double dz = event.getTo().getZ() - event.getFrom().getZ();
        double horizontal = Math.hypot(dx, dz);
        double vertical = event.getTo().getY() - event.getFrom().getY();
        if (horizontal > getConfig().getDouble("checks.movement.max-horizontal-speed", 1.25))
            flag(p, "Speed", String.format("horizontal=%.2f", horizontal));
        if (vertical > getConfig().getDouble("checks.movement.max-vertical-speed", 1.65)
                && !p.isOnGround() && !p.isJumping())
            flag(p, "Flight", String.format("vertical=%.2f", vertical));
    }

    @EventHandler(ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!getConfig().getBoolean("checks.combat.enabled", true)) return;
        if (!(event.getDamager() instanceof Player p) || !(event.getEntity() instanceof org.bukkit.entity.LivingEntity target)) return;
        if (p.getGameMode() != GameMode.SURVIVAL || p.isInsideVehicle()) return;
        double reach = p.getEyeLocation().distance(target.getBoundingBox().getCenter().toLocation(target.getWorld()));
        double max = getConfig().getDouble("checks.combat.max-reach", 4.2);
        if (reach > max) flag(p, "Reach", String.format("distance=%.2f", reach));
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwing(PlayerAnimationEvent event) {
        if (!getConfig().getBoolean("checks.autoclicker.enabled", true)) return;
        Player p = event.getPlayer();
        long now = System.currentTimeMillis();
        ClickSample sample = clicks.computeIfAbsent(p.getUniqueId(), k -> new ClickSample(now));
        if (now - sample.last < 1000) sample.count++;
        else {
            int count = sample.count;
            sample.count = 1;
            if (count >= getConfig().getInt("checks.autoclicker.minimum-cps", 22))
                flag(p, "AutoClicker", "swings-per-second=" + count);
        }
        sample.last = now;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!getConfig().getBoolean("checks.scaffold.enabled", false)) return;
        Player p = event.getPlayer();
        if (p.isOnGround() || p.isFlying() || p.isInsideVehicle()) return;
        Location below = p.getLocation().subtract(0, 1, 0);
        if (event.getBlockPlaced().getY() < p.getLocation().getY() - 1.2
                && below.getBlock().isPassable()) flag(p, "Scaffold", "air placement pattern");
    }

    @EventHandler public void onFlight(PlayerToggleFlightEvent event) {
        if (event.isFlying() && !event.getPlayer().getAllowFlight()
                && event.getPlayer().getGameMode() == GameMode.SURVIVAL)
            flag(event.getPlayer(), "Flight", "unexpected flight toggle");
    }

    @EventHandler public void onQuit(PlayerQuitEvent event) {
        clicks.remove(event.getPlayer().getUniqueId());
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("vac")) return false;
        if (!sender.hasPermission("vac.admin")) { sender.sendMessage(ChatColor.RED + "No permission."); return true; }
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sender.sendMessage(ChatColor.DARK_PURPLE + "Void Anti Cheat " + getPluginMeta().getVersion());
            sender.sendMessage(ChatColor.LIGHT_PURPLE + "/vac help, checks, info <player>, alerts, verbose, reload");
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "checks" -> sender.sendMessage(ChatColor.LIGHT_PURPLE + "Enabled: Speed, Flight, Reach, AutoClicker. Scaffold heuristic is opt-in. More checks are planned.");
            case "info" -> {
                if (args.length < 2) { sender.sendMessage("/vac info <player>"); return true; }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage(ChatColor.RED + "Player not online."); return true; }
                Map<String,Integer> data = violations.getOrDefault(target.getUniqueId(), Map.of());
                sender.sendMessage(ChatColor.LIGHT_PURPLE + "VAC violations for " + target.getName() + ": " + data);
            }
            case "alerts" -> { alerts = !alerts; sender.sendMessage("VAC alerts: " + alerts); }
            case "verbose" -> { verbose = !verbose; sender.sendMessage("VAC verbose: " + verbose); }
            case "reload" -> { reloadSettings(); sender.sendMessage(ChatColor.GREEN + "VAC configuration reloaded."); }
            default -> sender.sendMessage(ChatColor.RED + "Unknown subcommand. Use /vac help.");
        }
        return true;
    }

    private static final class ClickSample {
        long last; int count = 1;
        ClickSample(long now) { last = now; }
    }
}