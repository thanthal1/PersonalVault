package thanthal.personalvault;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.UUID;

public class PersonalVault extends JavaPlugin implements Listener {

    private final HashMap<UUID, Inventory> openVaults = new HashMap<>();

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);
        getLogger().info("PersonalVault enabled!");
    }

    @Override
    public void onDisable() {
        // Save all open vaults when plugin stops
        for (UUID uuid : openVaults.keySet()) {
            saveVault(uuid);
        }
        getLogger().info("PersonalVault disabled, all vaults saved.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        if (!player.hasPermission("pv.open")) {
            player.sendMessage(ChatColor.RED + "You don’t have permission to use the vault!");
            return true;
        }

        openVault(player);
        return true;
    }

    private void openVault(Player player) {
        UUID uuid = player.getUniqueId();
        File vaultFile = new File(getDataFolder(), "vaults/" + uuid + ".yml");

        Inventory vault = Bukkit.createInventory(null, 54, ChatColor.DARK_PURPLE + "Personal Vault");

        if (vaultFile.exists()) {
            FileConfiguration data = YamlConfiguration.loadConfiguration(vaultFile);
            for (int i = 0; i < vault.getSize(); i++) {
                if (data.contains("slot." + i)) {
                    vault.setItem(i, data.getItemStack("slot." + i));
                }
            }
        }

        openVaults.put(uuid, vault);
        player.openInventory(vault);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent e) {
        Player player = (Player) e.getPlayer();
        if (e.getView().getTitle().equals(ChatColor.DARK_PURPLE + "Personal Vault")) {
            saveVault(player.getUniqueId());
            openVaults.remove(player.getUniqueId());
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        UUID uuid = e.getPlayer().getUniqueId();
        if (openVaults.containsKey(uuid)) {
            saveVault(uuid);
            openVaults.remove(uuid);
        }
    }

    private void saveVault(UUID uuid) {
        Inventory vault = openVaults.get(uuid);
        if (vault == null) return;

        File dir = new File(getDataFolder(), "vaults");
        if (!dir.exists()) dir.mkdirs();

        File vaultFile = new File(dir, uuid + ".yml");
        FileConfiguration data = new YamlConfiguration();

        for (int i = 0; i < vault.getSize(); i++) {
            if (vault.getItem(i) != null && vault.getItem(i).getType() != Material.AIR) {
                data.set("slot." + i, vault.getItem(i));
            }
        }

        try {
            data.save(vaultFile);
        } catch (IOException ex) {
            getLogger().warning("Failed to save vault for " + uuid + ": " + ex.getMessage());
        }
    }
}
