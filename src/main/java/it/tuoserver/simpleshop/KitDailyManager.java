package it.tuoserver.simpleshop;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class KitDailyManager implements Listener {

    public static class KitInfo {
        public final String id;
        public final String displayName;
        public final Material icon;
        public final int minPriority;
        public final List<String> allowedRanks;
        public final int cooldownHours;
        public final double money;
        public final List<String> items;

        public KitInfo(String id, String displayName, Material icon, int minPriority,
                       List<String> allowedRanks, int cooldownHours, double money, List<String> items) {
            this.id = id;
            this.displayName = displayName;
            this.icon = icon;
            this.minPriority = minPriority;
            this.allowedRanks = allowedRanks;
            this.cooldownHours = cooldownHours;
            this.money = money;
            this.items = items;
        }
    }

    private final SimpleShop plugin;
    private final EconomyManager economy;
    private final RankClanManager rankClan;

    private final File kitsFile;
    private FileConfiguration kitsConfig;
    private final Map<String, KitInfo> kits = new LinkedHashMap<>();

    public KitDailyManager(SimpleShop plugin, EconomyManager economy, RankClanManager rankClan) {
        this.plugin = plugin;
        this.economy = economy;
        this.rankClan = rankClan;
        this.kitsFile = new File(plugin.getDataFolder(), "kits.yml");
        reload();
    }

    public void reload() {
        if (!kitsFile.exists()) {
            generateDefaultKits();
        }
        this.kitsConfig = YamlConfiguration.loadConfiguration(kitsFile);
        kits.clear();

        ConfigurationSection sec = kitsConfig.getConfigurationSection("kits");
        if (sec == null) return;

        for (String key : sec.getKeys(false)) {
            ConfigurationSection k = sec.getConfigurationSection(key);
            if (k == null) continue;
            String name = k.getString("nome", "&eKit " + key);
            Material icon = resolveMaterial(k.getString("icona", "CHEST"), Material.CHEST);
            int minPrio = k.getInt("priorita-minima", 1);
            List<String> allowed = k.getStringList("ranghi");
            int cd = k.getInt("cooldown-ore", 24);
            double money = k.getDouble("soldi", 0.0);
            List<String> items = k.getStringList("oggetti");

            kits.put(key.toLowerCase(), new KitInfo(key.toLowerCase(), name, icon, minPrio, allowed, cd, money, items));
        }
    }

    private void generateDefaultKits() {
        try {
            kitsFile.getParentFile().mkdirs();
            kitsFile.createNewFile();
        } catch (IOException ignored) {}

        YamlConfiguration cfg = new YamlConfiguration();

        // Starter (Rank 1+)
        addDefaultKit(cfg, "starter", "&7&lKit Starter", "LEATHER_CHESTPLATE", 1, Collections.singletonList("starter"), 12, 50.0,
                Arrays.asList("STONE_SWORD:1", "STONE_PICKAXE:1", "STONE_AXE:1", "BREAD:16", "TORCH:32"));

        // Member (Rank 2+)
        addDefaultKit(cfg, "membro", "&a&lKit Membro", "COPPER_SPEAR", 2, Collections.singletonList("member"), 24, 100.0,
                Arrays.asList("COPPER_HELMET:1", "COPPER_CHESTPLATE:1", "COPPER_LEGGINGS:1", "COPPER_BOOTS:1", "COPPER_SPEAR:1", "IRON_PICKAXE:1", "COOKED_BEEF:16"));

        // Knight (Rank 3+) - 2 Kits!
        addDefaultKit(cfg, "cavaliere", "&3&lKit Cavaliere", "IRON_SPEAR", 3, Collections.singletonList("knight"), 24, 200.0,
                Arrays.asList("IRON_HELMET:1", "IRON_CHESTPLATE:1", "IRON_LEGGINGS:1", "IRON_BOOTS:1", "IRON_SPEAR:1", "SHIELD:1", "GOLDEN_APPLE:2"));
        addDefaultKit(cfg, "minatore", "&3&lKit Minatore &7(Cavaliere+)", "IRON_PICKAXE", 3, Collections.singletonList("knight"), 24, 150.0,
                Arrays.asList("IRON_PICKAXE:2", "IRON_SHOVEL:1", "TORCH:64", "LADDER:32", "COOKED_BEEF:16"));

        // VIP (Rank 4+) - 2 Kits!
        addDefaultKit(cfg, "vip", "&e&lKit VIP", "DIAMOND_SWORD", 4, Collections.singletonList("vip"), 24, 400.0,
                Arrays.asList("DIAMOND_SWORD:1", "DIAMOND_SPEAR:1", "IRON_CHESTPLATE:1", "IRON_LEGGINGS:1", "GOLDEN_APPLE:4", "EXPERIENCE_BOTTLE:16"));
        addDefaultKit(cfg, "costruttore", "&e&lKit Costruttore &7(VIP+)", "QUARTZ_BLOCK", 4, Collections.singletonList("vip"), 24, 250.0,
                Arrays.asList("QUARTZ_BLOCK:64", "OAK_LOG:64", "GLASS:64", "STONE_BRICKS:64", "SCAFFOLDING:32", "IRON_AXE:1"));

        // MVP (Rank 5+) - 3 Kits!
        addDefaultKit(cfg, "mvp", "&b&lKit MVP", "DIAMOND_CHESTPLATE", 5, Collections.singletonList("mvp"), 24, 750.0,
                Arrays.asList("DIAMOND_HELMET:1", "DIAMOND_CHESTPLATE:1", "DIAMOND_LEGGINGS:1", "DIAMOND_BOOTS:1", "DIAMOND_PICKAXE:1", "GOLDEN_APPLE:6"));
        addDefaultKit(cfg, "pvp", "&b&lKit Combattente &7(MVP+)", "WIND_CHARGE", 5, Collections.singletonList("mvp"), 24, 500.0,
                Arrays.asList("DIAMOND_SPEAR:1", "CROSSBOW:1", "SPECTRAL_ARROW:32", "WIND_CHARGE:16", "SHIELD:1", "GOLDEN_APPLE:4"));
        addDefaultKit(cfg, "avventuriero", "&b&lKit Esploratore &7(MVP+)", "SPYGLASS", 5, Collections.singletonList("mvp"), 24, 500.0,
                Arrays.asList("SPYGLASS:1", "COMPASS:1", "SADDLE:1", "DIAMOND_HORSE_ARMOR:1", "ENDER_PEARL:8", "FIREWORK_ROCKET:32"));

        // Elite (Rank 6+) - 2 Kits!
        addDefaultKit(cfg, "elite", "&d&lKit Elite", "TRIDENT", 6, Collections.singletonList("elite"), 24, 1200.0,
                Arrays.asList("DIAMOND_HELMET:1", "DIAMOND_CHESTPLATE:1", "DIAMOND_LEGGINGS:1", "DIAMOND_BOOTS:1", "TRIDENT:1", "DIAMOND_NAUTILUS_ARMOR:1", "EXPERIENCE_BOTTLE:32"));
        addDefaultKit(cfg, "pozioni", "&d&lKit Alchimista &7(Elite+)", "BREWING_STAND", 6, Collections.singletonList("elite"), 24, 600.0,
                Arrays.asList("BREWING_STAND:1", "BLAZE_POWDER:16", "NETHER_WART:32", "GOLDEN_CARROT:32", "GLASS_BOTTLE:32", "GLOWSTONE_DUST:16"));

        // Legend (Rank 7+) - 2 Kits!
        addDefaultKit(cfg, "leggenda", "&6&lKit Leggenda", "NETHERITE_SPEAR", 7, Collections.singletonList("legend"), 24, 2500.0,
                Arrays.asList("NETHERITE_HELMET:1", "NETHERITE_CHESTPLATE:1", "NETHERITE_SWORD:1", "NETHERITE_SPEAR:1", "TOTEM_OF_UNDYING:1", "ENCHANTED_GOLDEN_APPLE:1"));
        addDefaultKit(cfg, "reale", "&6&lKit Cavalcature Reali &7(Leggenda+)", "NETHERITE_HORSE_ARMOR", 7, Collections.singletonList("legend"), 24, 1500.0,
                Arrays.asList("NETHERITE_HORSE_ARMOR:1", "NETHERITE_NAUTILUS_ARMOR:1", "SADDLE:2", "DIAMOND:8", "GOLDEN_APPLE:8"));

        // Staff (Rank 9+)
        addDefaultKit(cfg, "staff", "&4&lKit Staff", "MACE", 9, Arrays.asList("admin", "owner"), 12, 5000.0,
                Arrays.asList("NETHERITE_HELMET:1", "NETHERITE_CHESTPLATE:1", "NETHERITE_LEGGINGS:1", "NETHERITE_BOOTS:1", "MACE:1", "TOTEM_OF_UNDYING:2"));

        try {
            cfg.save(kitsFile);
        } catch (IOException ignored) {}
    }

    private void addDefaultKit(FileConfiguration cfg, String id, String name, String icon, int minPrio,
                               List<String> ranks, int cdHours, double money, List<String> items) {
        String p = "kits." + id;
        cfg.set(p + ".nome", name);
        cfg.set(p + ".icona", icon);
        cfg.set(p + ".priorita-minima", minPrio);
        cfg.set(p + ".ranghi", ranks);
        cfg.set(p + ".cooldown-ore", cdHours);
        cfg.set(p + ".soldi", money);
        cfg.set(p + ".oggetti", items);
    }

    public Set<String> getKitIds() {
        return kits.keySet();
    }

    public boolean canUseKit(Player player, KitInfo kit) {
        if (player.isOp()) return true;
        RankClanManager.RankInfo pRank = rankClan.getPlayerRank(player.getUniqueId());
        if (pRank.getPriority() >= kit.minPriority) return true;
        for (String r : kit.allowedRanks) {
            if (pRank.getId().equalsIgnoreCase(r)) return true;
        }
        return false;
    }

    public long getRemainingCooldownMs(UUID uuid, KitInfo kit) {
        long lastClaim = rankClan.getPlayersConfig().getLong("players." + uuid + ".kit-cd." + kit.id, 0L);
        long cdMs = kit.cooldownHours * 3600L * 1000L;
        long elapsed = System.currentTimeMillis() - lastClaim;
        return Math.max(0L, cdMs - elapsed);
    }

    public void claimKit(Player player, String kitId) {
        KitInfo kit = kits.get(kitId.toLowerCase());
        if (kit == null) {
            player.sendMessage(color("&cKit non trovato! Usa &e/kit &cper vedere tutti i kit."));
            return;
        }
        if (!canUseKit(player, kit)) {
            player.sendMessage(color("&cIl tuo rango non sblocca questo kit!"));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }
        long rem = getRemainingCooldownMs(player.getUniqueId(), kit);
        if (rem > 0) {
            player.sendMessage(color("&cDevi aspettare ancora &e" + formatDuration(rem) + " &cprima di riscattare questo kit."));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
            return;
        }

        giveItemList(player, kit.items);
        if (kit.money > 0) {
            economy.addBalance(player.getUniqueId(), kit.money);
            rankClan.updatePlayerVisuals(player);
        }

        rankClan.getPlayersConfig().set("players." + player.getUniqueId() + ".kit-cd." + kit.id, System.currentTimeMillis());
        rankClan.savePlayersConfig();

        String currency = plugin.getConfig().getString("valuta", "$");
        player.sendMessage(color("&aHai riscattato " + kit.displayName + " &a(+" + economy.format(kit.money) + currency + ")!"));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.3f);
    }

    public void openKitGui(Player player) {
        Inventory gui = Bukkit.createInventory(new GuiHolder(GuiHolder.Type.KITS, 0, null), 54,
                color("&6&lKit del Server &8- &0Scegli un Kit"));

        ItemStack filler = makeIcon(Material.BLACK_STAINED_GLASS_PANE, " ", Collections.<String>emptyList());
        for (int i = 0; i < 54; i++) gui.setItem(i, filler);

        int[] slots = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
        int idx = 0;
        String currency = plugin.getConfig().getString("valuta", "$");

        for (KitInfo kit : kits.values()) {
            if (idx >= slots.length) break;
            boolean unlocked = canUseKit(player, kit);
            long rem = getRemainingCooldownMs(player.getUniqueId(), kit);

            List<String> lore = new ArrayList<>();
            lore.add(color("&7Ricompensa: &a+" + economy.format(kit.money) + currency));
            lore.add(color("&7Cooldown: &e" + kit.cooldownHours + " ore"));
            lore.add("");
            for (String itemStr : kit.items) {
                String[] parts = itemStr.split(":");
                String matNice = parts[0].toLowerCase().replace("_", " ");
                String amt = parts.length > 1 ? parts[1] : "1";
                lore.add(color("&8• &f" + amt + "x " + matNice));
            }
            lore.add("");
            if (!unlocked) {
                lore.add(color("&c&lBLOCCATO &7(Richiede un rango superiore)"));
            } else if (rem > 0) {
                lore.add(color("&e&lIN ATTESA: &f" + formatDuration(rem)));
            } else {
                lore.add(color("&a&lPRONTO! Click per riscattare"));
            }

            Material displayMat = unlocked ? kit.icon : Material.IRON_BARS;
            gui.setItem(slots[idx++], makeIcon(displayMat, color(kit.displayName), lore));
        }

        player.openInventory(gui);
    }

    public void openDailyGui(Player player) {
        Inventory gui = Bukkit.createInventory(new GuiHolder(GuiHolder.Type.DAILY, 0, null), 27,
                color("&6&lRicompensa Giornaliera"));
        ItemStack filler = makeIcon(Material.BLACK_STAINED_GLASS_PANE, " ", Collections.<String>emptyList());
        for (int i = 0; i < 27; i++) gui.setItem(i, filler);

        long last = rankClan.getPlayersConfig().getLong("players." + player.getUniqueId() + ".daily-last", 0L);
        long rem = Math.max(0L, (24L * 3600L * 1000L) - (System.currentTimeMillis() - last));
        double dailyMoney = plugin.getConfig().getDouble("daily.soldi-tutti", 150.0);
        String currency = plugin.getConfig().getString("valuta", "$");

        List<String> lore = new ArrayList<>();
        lore.add(color("&7Soldi giornalieri: &a+" + economy.format(dailyMoney) + currency));
        for (String itemStr : plugin.getConfig().getStringList("daily.oggetti-tutti")) {
            lore.add(color("&8• &f" + itemStr.replace(":", " x")));
        }
        lore.add("");
        if (rem > 0) {
            lore.add(color("&cTorna tra &e" + formatDuration(rem)));
        } else {
            lore.add(color("&a&lClick per riscattare ora!"));
        }

        gui.setItem(13, makeIcon(rem > 0 ? Material.MINECART : Material.CHEST_MINECART,
                color("&e&lPremio Giornaliero"), lore));
        player.openInventory(gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof GuiHolder)) return;
        GuiHolder holder = (GuiHolder) event.getInventory().getHolder();
        if (holder.getType() != GuiHolder.Type.KITS && holder.getType() != GuiHolder.Type.DAILY) return;

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();

        if (holder.getType() == GuiHolder.Type.KITS) {
            if (event.getCurrentItem() == null || event.getCurrentItem().getItemMeta() == null) return;
            String clickedName = event.getCurrentItem().getItemMeta().getDisplayName();
            for (KitInfo kit : kits.values()) {
                if (color(kit.displayName).equals(clickedName)) {
                    player.closeInventory();
                    claimKit(player, kit.id);
                    return;
                }
            }
        } else if (holder.getType() == GuiHolder.Type.DAILY && event.getSlot() == 13) {
            long last = rankClan.getPlayersConfig().getLong("players." + player.getUniqueId() + ".daily-last", 0L);
            long rem = Math.max(0L, (24L * 3600L * 1000L) - (System.currentTimeMillis() - last));
            if (rem > 0) {
                player.sendMessage(color("&cHai già riscattato il premio giornaliero! Torna tra &e" + formatDuration(rem) + "&c."));
                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1f, 1f);
                return;
            }
            double dailyMoney = plugin.getConfig().getDouble("daily.soldi-tutti", 150.0);
            economy.addBalance(player.getUniqueId(), dailyMoney);
            giveItemList(player, plugin.getConfig().getStringList("daily.oggetti-tutti"));
            rankClan.getPlayersConfig().set("players." + player.getUniqueId() + ".daily-last", System.currentTimeMillis());
            rankClan.savePlayersConfig();
            rankClan.updatePlayerVisuals(player);

            String currency = plugin.getConfig().getString("valuta", "$");
            player.sendMessage(color("&aHai riscattato la ricompensa giornaliera (+&e" + economy.format(dailyMoney) + currency + "&a)!"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
            player.closeInventory();
        }
    }

    private void giveItemList(Player player, List<String> itemStrings) {
        for (String entry : itemStrings) {
            String[] parts = entry.split(":");
            Material mat = resolveMaterial(parts[0], null);
            if (mat == null || !mat.isItem()) continue;
            int amount = 1;
            if (parts.length > 1) {
                try {
                    amount = Math.max(1, Integer.parseInt(parts[1].trim()));
                } catch (NumberFormatException ignored) {}
            }
            HashMap<Integer, ItemStack> overflow = player.getInventory().addItem(new ItemStack(mat, amount));
            for (ItemStack drop : overflow.values()) {
                player.getWorld().dropItemNaturally(player.getLocation(), drop);
            }
        }
    }

    private Material resolveMaterial(String name, Material fallback) {
        Material m = Material.matchMaterial(name.trim().toUpperCase());
        return m != null ? m : fallback;
    }

    private String formatDuration(long ms) {
        long totalSec = ms / 1000L;
        long hours = totalSec / 3600L;
        long mins = (totalSec % 3600L) / 60L;
        if (hours > 0) return hours + "h " + mins + "m";
        return Math.max(1, mins) + "m";
    }

    private ItemStack makeIcon(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
