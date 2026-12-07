package it.tuoserver.simpleshop;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class RegionManager implements Listener {

    public static class ProtectedRegion {
        public final String name;
        public final String world;
        public final int minX, minY, minZ;
        public final int maxX, maxY, maxZ;
        public boolean enabled;
        public boolean override;
        public boolean denyBreak;
        public boolean denyPlace;
        public boolean denyInteract;
        public boolean denyPvp;

        public ProtectedRegion(String name, String world, int minX, int minY, int minZ,
                               int maxX, int maxY, int maxZ, boolean enabled, boolean override,
                               boolean denyBreak, boolean denyPlace, boolean denyInteract, boolean denyPvp) {
            this.name = name;
            this.world = world;
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
            this.enabled = enabled;
            this.override = override;
            this.denyBreak = denyBreak;
            this.denyPlace = denyPlace;
            this.denyInteract = denyInteract;
            this.denyPvp = denyPvp;
        }

        public boolean contains(Location loc) {
            if (loc == null || loc.getWorld() == null) return false;
            if (!loc.getWorld().getName().equals(world)) return false;
            int x = loc.getBlockX();
            int y = loc.getBlockY();
            int z = loc.getBlockZ();
            return x >= minX && x <= maxX
                    && y >= minY && y <= maxY
                    && z >= minZ && z <= maxZ;
        }

        public int getWidth() {
            return (maxX - minX) + 1;
        }

        public int getHeight() {
            return (maxY - minY) + 1;
        }

        public int getLength() {
            return (maxZ - minZ) + 1;
        }

        public long getVolume() {
            return (long) getWidth() * getHeight() * getLength();
        }
    }

    private final SimpleShop plugin;
    private final AdminSmpManager adminSmp;
    private final NamespacedKey wandKey;

    private final File regionsFile;
    private FileConfiguration regionsConfig;

    private final Map<String, ProtectedRegion> regions = new LinkedHashMap<>();
    private final Map<UUID, Location> pos1Map = new HashMap<>();
    private final Map<UUID, Location> pos2Map = new HashMap<>();

    public RegionManager(SimpleShop plugin, AdminSmpManager adminSmp) {
        this.plugin = plugin;
        this.adminSmp = adminSmp;
        this.wandKey = new NamespacedKey(plugin, "region_wand");
        this.regionsFile = new File(plugin.getDataFolder(), "regions.yml");
        load();
    }

    public void load() {
        regions.clear();
        if (!regionsFile.exists()) {
            try {
                regionsFile.getParentFile().mkdirs();
                regionsFile.createNewFile();
            } catch (IOException ignored) {}
        }
        this.regionsConfig = YamlConfiguration.loadConfiguration(regionsFile);

        ConfigurationSection sec = regionsConfig.getConfigurationSection("regions");
        if (sec == null) return;

        for (String key : sec.getKeys(false)) {
            ConfigurationSection r = sec.getConfigurationSection(key);
            if (r == null) continue;
            String world = r.getString("world", "world");
            int minX = r.getInt("minX");
            int minY = r.getInt("minY");
            int minZ = r.getInt("minZ");
            int maxX = r.getInt("maxX");
            int maxY = r.getInt("maxY");
            int maxZ = r.getInt("maxZ");
            boolean enabled = r.getBoolean("enabled", true);
            boolean override = r.getBoolean("override", false);
            boolean denyBreak = r.getBoolean("denyBreak", true);
            boolean denyPlace = r.getBoolean("denyPlace", true);
            boolean denyInteract = r.getBoolean("denyInteract", true);
            boolean denyPvp = r.getBoolean("denyPvp", true);

            regions.put(key.toLowerCase(), new ProtectedRegion(
                    key, world, minX, minY, minZ, maxX, maxY, maxZ,
                    enabled, override, denyBreak, denyPlace, denyInteract, denyPvp
            ));
        }
    }

    public void save() {
        regionsConfig.set("regions", null);
        for (ProtectedRegion r : regions.values()) {
            String path = "regions." + r.name;
            regionsConfig.set(path + ".world", r.world);
            regionsConfig.set(path + ".minX", r.minX);
            regionsConfig.set(path + ".minY", r.minY);
            regionsConfig.set(path + ".minZ", r.minZ);
            regionsConfig.set(path + ".maxX", r.maxX);
            regionsConfig.set(path + ".maxY", r.maxY);
            regionsConfig.set(path + ".maxZ", r.maxZ);
            regionsConfig.set(path + ".enabled", r.enabled);
            regionsConfig.set(path + ".override", r.override);
            regionsConfig.set(path + ".denyBreak", r.denyBreak);
            regionsConfig.set(path + ".denyPlace", r.denyPlace);
            regionsConfig.set(path + ".denyInteract", r.denyInteract);
            regionsConfig.set(path + ".denyPvp", r.denyPvp);
        }
        try {
            regionsConfig.save(regionsFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Errore nel salvataggio di regions.yml!");
        }
    }

    public Collection<ProtectedRegion> getRegions() {
        return regions.values();
    }

    public ProtectedRegion getRegion(String name) {
        return regions.get(name.toLowerCase());
    }

    /**
     * Resolves which zone controls a location:
     * 1. Active Override Zones (/orzone) always win over normal zones (smallest volume wins if nested).
     * 2. Otherwise, active Normal Zones (/zone) apply (smallest volume wins if nested).
     */
    private ProtectedRegion getEffectiveRegionAt(Location loc) {
        ProtectedRegion bestOverride = null;
        ProtectedRegion bestNormal = null;

        for (ProtectedRegion r : regions.values()) {
            if (!r.enabled || !r.contains(loc)) continue;
            if (r.override) {
                if (bestOverride == null || r.getVolume() < bestOverride.getVolume()) {
                    bestOverride = r;
                }
            } else {
                if (bestNormal == null || r.getVolume() < bestNormal.getVolume()) {
                    bestNormal = r;
                }
            }
        }
        return bestOverride != null ? bestOverride : bestNormal;
    }

    // ==================== WAND & SELECTION ====================

    public void giveWand(Player player) {
        ItemStack wand = new ItemStack(Material.GOLDEN_AXE, 1);
        ItemMeta meta = wand.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color("&6&lAscia Selezione Zone &7(Owner)"));
            meta.setLore(Arrays.asList(
                    color("&eClick Sinistro su un blocco: &fAngolo 1"),
                    color("&eClick Destro su un blocco: &fAngolo 2"),
                    "",
                    color("&7Usa &a/zone create <nome> &7(zona normale)"),
                    color("&7Oppure &b/orzone create <nome> &7(sovrascrive zone normali)")
            ));
            meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte) 1);
            wand.setItemMeta(meta);
        }
        player.getInventory().addItem(wand);
        player.sendMessage(color("&aHai ricevuto l'&6Ascia Selezione Zone&a!"));
        player.sendMessage(color("&7Sinistro = Angolo 1 | Destro = Angolo 2 | Poi &e/zone create <nome> &7o &b/orzone create <nome>"));
    }

    private boolean isWand(ItemStack item) {
        if (item == null || item.getType() != Material.GOLDEN_AXE || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE);
    }

    public boolean createRegionFromSelection(Player player, String rawName, boolean isOverride) {
        String cleanName = rawName.toLowerCase().replaceAll("[^a-z0-9_-]", "");
        if (cleanName.isEmpty()) {
            player.sendMessage(color("&cNome zona non valido! Usa solo lettere e numeri (es. spawn)."));
            return false;
        }
        if (regions.containsKey(cleanName)) {
            player.sendMessage(color("&cEsiste già una zona chiamata &e" + cleanName + "&c! Usa &e/zone edit " + cleanName));
            return false;
        }

        Location p1 = pos1Map.get(player.getUniqueId());
        Location p2 = pos2Map.get(player.getUniqueId());
        if (p1 == null || p2 == null) {
            player.sendMessage(color("&cDevi prima selezionare entrambi gli angoli con l'Ascia d'Oro (/wand)!"));
            return false;
        }
        if (!p1.getWorld().getName().equals(p2.getWorld().getName())) {
            player.sendMessage(color("&cI due angoli devono trovarsi nello stesso mondo!"));
            return false;
        }

        int minX = Math.min(p1.getBlockX(), p2.getBlockX());
        int minY = Math.min(p1.getBlockY(), p2.getBlockY());
        int minZ = Math.min(p1.getBlockZ(), p2.getBlockZ());
        int maxX = Math.max(p1.getBlockX(), p2.getBlockX());
        int maxY = Math.max(p1.getBlockY(), p2.getBlockY());
        int maxZ = Math.max(p1.getBlockZ(), p2.getBlockZ());

        // Override zones default to allowing build/break/interact so rooms inside protected areas work immediately
        boolean defaultDenyBuild = !isOverride;

        ProtectedRegion region = new ProtectedRegion(
                cleanName, p1.getWorld().getName(),
                minX, minY, minZ, maxX, maxY, maxZ,
                true, isOverride, defaultDenyBuild, defaultDenyBuild, defaultDenyBuild, true
        );
        regions.put(cleanName, region);
        save();

        String typeTag = isOverride ? "&b[OVERRIDE]" : "&6[NORMALE]";
        player.sendMessage(color("&aZona " + typeTag + " &e" + cleanName + " &acreata! (" + region.getWidth() + "x" + region.getHeight() + "x" + region.getLength() + ")"));
        openRegionEditGui(player, cleanName);
        return true;
    }

    public boolean toggleRegion(String name) {
        ProtectedRegion r = getRegion(name);
        if (r == null) return false;
        r.enabled = !r.enabled;
        save();
        return true;
    }

    public boolean deleteRegion(String name) {
        if (regions.remove(name.toLowerCase()) == null) return false;
        save();
        return true;
    }

    // ==================== GUIS ====================

    public void openRegionListGui(Player player, boolean onlyOverrides) {
        if (!adminSmp.isOwner(player)) {
            player.sendMessage(color("&cSolo gli Owner configurati in config.yml possono gestire le zone."));
            return;
        }

        String title = onlyOverrides ? "&b&lZone Override (/orzone)" : "&6&lZone Protette del Server";
        Inventory gui = Bukkit.createInventory(new GuiHolder(GuiHolder.Type.REGION_LIST, 0, null), 54, color(title));

        int slot = 0;
        for (ProtectedRegion r : regions.values()) {
            if (onlyOverrides && !r.override) continue;
            if (slot >= 45) break;
            Material iconMat = r.override
                    ? (r.enabled ? Material.CYAN_WOOL : Material.ORANGE_WOOL)
                    : (r.enabled ? Material.LIME_WOOL : Material.RED_WOOL);
            String statusText = r.enabled ? "&aATTIVA" : "&cDISATTIVATA (Modificabile)";
            String modeText = r.override ? "&b&lOVERRIDE (Sovrascrive zone normali)" : "&6NORMALE";
            gui.setItem(slot++, makeIcon(iconMat, color("&e&l" + r.name), Arrays.asList(
                    color("&7Tipo: " + modeText),
                    color("&7Stato: " + statusText),
                    color("&7Mondo: &f" + r.world),
                    color("&7Dimensioni: &b" + r.getWidth() + " x " + r.getHeight() + " x " + r.getLength()),
                    "",
                    color("&7Rompere Blocchi: " + (r.denyBreak ? "&cVIETATO" : "&aPERMESSO")),
                    color("&7Piazzare Blocchi: " + (r.denyPlace ? "&cVIETATO" : "&aPERMESSO")),
                    color("&7Interagire Blocchi: " + (r.denyInteract ? "&cVIETATO" : "&aPERMESSO")),
                    color("&7PvP: " + (r.denyPvp ? "&cVIETATO" : "&aPERMESSO")),
                    "",
                    color("&aClick per configurare o attivare/disattivare")
            )));
        }

        ItemStack bar = makeIcon(Material.GRAY_STAINED_GLASS_PANE, " ", Collections.<String>emptyList());
        for (int i = 45; i < 54; i++) gui.setItem(i, bar);

        gui.setItem(49, makeIcon(Material.GOLDEN_AXE, color("&6&lPrendi Ascia Selezione"),
                Collections.singletonList(color("&7Click per ricevere l'ascia di selezione"))));

        player.openInventory(gui);
    }

    public void openRegionEditGui(Player player, String regionName) {
        if (!adminSmp.isOwner(player)) {
            player.sendMessage(color("&cSolo gli Owner configurati in config.yml possono gestire le zone."));
            return;
        }

        ProtectedRegion r = getRegion(regionName);
        if (r == null) {
            player.sendMessage(color("&cZona non trovata."));
            return;
        }

        Inventory gui = Bukkit.createInventory(new GuiHolder(GuiHolder.Type.REGION_EDIT, 0, r.name), 27,
                color("&6&lZona: &0" + r.name));
        ItemStack filler = makeIcon(Material.BLACK_STAINED_GLASS_PANE, " ", Collections.<String>emptyList());
        for (int i = 0; i < 27; i++) gui.setItem(i, filler);

        gui.setItem(10, makeIcon(
                r.enabled ? Material.LIME_DYE : Material.GRAY_DYE,
                color("&e&lStato Protezione Zona"),
                Arrays.asList(
                        color("&7Stato attuale: " + (r.enabled ? "&a&lATTIVA" : "&c&lDISATTIVATA")),
                        color("&7Disattivala temporaneamente per"),
                        color("&7costruire o modificare questa zona."),
                        "",
                        color("&fClick per attivare / disattivare")
                )
        ));

        gui.setItem(11, makeIcon(
                r.override ? Material.NETHER_STAR : Material.PAPER,
                color("&b&lPriorità Override (/orzone)"),
                Arrays.asList(
                        color("&7Modalità: " + (r.override ? "&b&lOVERRIDE ATTIVO" : "&6NORMALE")),
                        color("&7Se attivo, questa zona sovrascrive"),
                        color("&7le regole delle zone normali intorno."),
                        "",
                        color("&fClick per cambiare modalità")
                )
        ));

        gui.setItem(12, makeIcon(
                Material.IRON_PICKAXE,
                color("&e&lRompere Blocchi"),
                Arrays.asList(
                        color("&7Regola attuale: " + (r.denyBreak ? "&cVIETATO (Protetto)" : "&aPERMESSO")),
                        "",
                        color("&fClick per cambiare")
                )
        ));

        gui.setItem(13, makeIcon(
                Material.GRASS_BLOCK,
                color("&e&lPiazzare Blocchi"),
                Arrays.asList(
                        color("&7Regola attuale: " + (r.denyPlace ? "&cVIETATO (Protetto)" : "&aPERMESSO")),
                        "",
                        color("&fClick per cambiare")
                )
        ));

        gui.setItem(14, makeIcon(
                Material.CHEST,
                color("&e&lInteragire con Blocchi"),
                Arrays.asList(
                        color("&7Casse, porte, bottoni, leve, botole, ecc."),
                        color("&7Regola attuale: " + (r.denyInteract ? "&cVIETATO (Protetto)" : "&aPERMESSO")),
                        "",
                        color("&fClick per cambiare")
                )
        ));

        gui.setItem(16, makeIcon(
                Material.DIAMOND_SWORD,
                color("&e&lPvP / Combattimento"),
                Arrays.asList(
                        color("&7Regola attuale: " + (r.denyPvp ? "&cVIETATO (Safezone)" : "&aPERMESSO")),
                        "",
                        color("&fClick per cambiare")
                )
        ));

        gui.setItem(22, makeIcon(Material.BARRIER, color("&c&lTutte le Zone"), Collections.<String>emptyList()));
        player.openInventory(gui);
    }

    @EventHandler
    public void onGuiClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof GuiHolder)) return;
        GuiHolder holder = (GuiHolder) event.getInventory().getHolder();
        GuiHolder.Type type = holder.getType();

        if (type != GuiHolder.Type.REGION_LIST && type != GuiHolder.Type.REGION_EDIT) return;

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        int slot = event.getSlot();

        if (type == GuiHolder.Type.REGION_LIST) {
            if (slot == 49) {
                giveWand(player);
                player.closeInventory();
                return;
            }
            if (slot >= 0 && slot < 45 && event.getCurrentItem() != null && event.getCurrentItem().getItemMeta() != null) {
                String name = ChatColor.stripColor(event.getCurrentItem().getItemMeta().getDisplayName());
                if (getRegion(name) != null) {
                    player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.2f);
                    openRegionEditGui(player, name);
                }
            }
            return;
        }

        if (type == GuiHolder.Type.REGION_EDIT) {
            if (slot == 22) {
                openRegionListGui(player, false);
                return;
            }
            ProtectedRegion r = getRegion(holder.getExtra());
            if (r == null) return;

            if (slot == 10) r.enabled = !r.enabled;
            else if (slot == 11) r.override = !r.override;
            else if (slot == 12) r.denyBreak = !r.denyBreak;
            else if (slot == 13) r.denyPlace = !r.denyPlace;
            else if (slot == 14) r.denyInteract = !r.denyInteract;
            else if (slot == 16) r.denyPvp = !r.denyPvp;
            else return;

            save();
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.3f);
            openRegionEditGui(player, r.name);
        }
    }

    // ==================== WAND CLICK & PROTECTION EVENTS ====================

    @EventHandler(priority = EventPriority.HIGH)
    public void onWandSelect(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Player player = event.getPlayer();
        if (!isWand(player.getInventory().getItemInMainHand())) return;

        if (!adminSmp.isOwner(player)) {
            player.sendMessage(color("&cSolo gli Owner configurati in config.yml possono usare quest'ascia."));
            event.setCancelled(true);
            return;
        }

        Block clicked = event.getClickedBlock();
        if (clicked == null) return;

        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            event.setCancelled(true);
            pos1Map.put(player.getUniqueId(), clicked.getLocation());
            sendSelectionStatus(player, 1, clicked.getLocation());
        } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            pos2Map.put(player.getUniqueId(), clicked.getLocation());
            sendSelectionStatus(player, 2, clicked.getLocation());
        }
    }

    private void sendSelectionStatus(Player player, int corner, Location loc) {
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.4f);
        player.sendMessage(color("&6[Zone] &aAngolo " + corner + " impostato: &e"
                + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ()));

        Location p1 = pos1Map.get(player.getUniqueId());
        Location p2 = pos2Map.get(player.getUniqueId());
        if (p1 != null && p2 != null && p1.getWorld().equals(p2.getWorld())) {
            int w = Math.abs(p1.getBlockX() - p2.getBlockX()) + 1;
            int h = Math.abs(p1.getBlockY() - p2.getBlockY()) + 1;
            int l = Math.abs(p1.getBlockZ() - p2.getBlockZ()) + 1;
            player.sendMessage(color("&7Dimensioni: &b" + w + " (Larghezza) x " + h + " (Altezza) x " + l + " (Lunghezza)"));
            player.sendMessage(color("&7Usa &a/zone create <nome> &7oppure &b/orzone create <nome>&7."));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        ProtectedRegion r = getEffectiveRegionAt(event.getBlock().getLocation());
        if (r != null && r.denyBreak) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(color("&cNon puoi rompere blocchi in questa zona protetta!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        ProtectedRegion r = getEffectiveRegionAt(event.getBlock().getLocation());
        if (r != null && r.denyPlace) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(color("&cNon puoi piazzare blocchi in questa zona protetta!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        ProtectedRegion r = getEffectiveRegionAt(event.getBlock().getLocation());
        if (r != null && r.denyPlace) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(color("&cNon puoi usare secchi in questa zona protetta!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        ProtectedRegion r = getEffectiveRegionAt(event.getBlock().getLocation());
        if (r != null && r.denyBreak) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(color("&cNon puoi raccogliere liquidi in questa zona protetta!"));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockInteract(PlayerInteractEvent event) {
        Block clicked = event.getClickedBlock();
        if (clicked == null) return;

        if (event.getAction() == Action.PHYSICAL) {
            ProtectedRegion r = getEffectiveRegionAt(clicked.getLocation());
            if (r != null && r.denyInteract) {
                event.setCancelled(true);
            }
            return;
        }

        if (event.getAction() == Action.RIGHT_CLICK_BLOCK && clicked.getType().isInteractable()) {
            if (isWand(event.getPlayer().getInventory().getItemInMainHand()) && adminSmp.isOwner(event.getPlayer())) {
                return;
            }
            ProtectedRegion r = getEffectiveRegionAt(clicked.getLocation());
            if (r != null && r.denyInteract) {
                event.setCancelled(true);
                if (event.getHand() == EquipmentSlot.HAND) {
                    event.getPlayer().sendMessage(color("&cNon puoi interagire con questo blocco in questa zona protetta!"));
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPvpDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player)) return;
        Player victim = (Player) event.getEntity();
        Player attacker = null;

        if (event.getDamager() instanceof Player) {
            attacker = (Player) event.getDamager();
        } else if (event.getDamager() instanceof Projectile) {
            Projectile proj = (Projectile) event.getDamager();
            if (proj.getShooter() instanceof Player) {
                attacker = (Player) proj.getShooter();
            }
        }

        if (attacker == null || attacker.equals(victim)) return;

        ProtectedRegion victimReg = getEffectiveRegionAt(victim.getLocation());
        ProtectedRegion attackerReg = getEffectiveRegionAt(attacker.getLocation());
        if ((victimReg != null && victimReg.denyPvp) || (attackerReg != null && attackerReg.denyPvp)) {
            event.setCancelled(true);
            attacker.sendMessage(color("&cIl PvP è disabilitato in questa zona!"));
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pos1Map.remove(event.getPlayer().getUniqueId());
        pos2Map.remove(event.getPlayer().getUniqueId());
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
