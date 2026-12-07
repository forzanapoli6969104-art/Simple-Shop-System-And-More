package it.tuoserver.simpleshop;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class RankClanManager implements Listener {

    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");

    public static class RankInfo {
        private final String id;
        private final int priority;
        private final String prefix;
        private final int maxHomes;

        public RankInfo(String id, int priority, String prefix, int maxHomes) {
            this.id = id;
            this.priority = priority;
            this.prefix = prefix;
            this.maxHomes = maxHomes;
        }

        public String getId() {
            return id;
        }

        public int getPriority() {
            return priority;
        }

        public String getPrefix() {
            return prefix;
        }

        public int getMaxHomes() {
            return maxHomes;
        }
    }

    private final SimpleShop plugin;
    private final EconomyManager economy;
    private AdminSmpManager adminSmpManager;

    private final File ranksFile;
    private final File playersFile;
    private final File clansFile;

    private FileConfiguration ranksConfig;
    private FileConfiguration playersConfig;
    private FileConfiguration clansConfig;

    private final Map<String, RankInfo> ranks = new LinkedHashMap<>();
    private final Map<UUID, String> pendingClanInvites = new HashMap<>();

    public RankClanManager(SimpleShop plugin, EconomyManager economy) {
        this.plugin = plugin;
        this.economy = economy;
        this.ranksFile = new File(plugin.getDataFolder(), "ranks.yml");
        this.playersFile = new File(plugin.getDataFolder(), "players.yml");
        this.clansFile = new File(plugin.getDataFolder(), "clans.yml");
        loadAll();
    }

    public void setAdminSmpManager(AdminSmpManager adminSmpManager) {
        this.adminSmpManager = adminSmpManager;
    }

    public void reload() {
        loadAll();
        updateAllPlayersVisuals();
    }

    public void loadAll() {
        if (!ranksFile.exists()) {
            generateDefaultRanks();
        }
        this.ranksConfig = YamlConfiguration.loadConfiguration(ranksFile);

        if (!playersFile.exists()) {
            try {
                playersFile.getParentFile().mkdirs();
                playersFile.createNewFile();
            } catch (IOException ignored) {}
        }
        this.playersConfig = YamlConfiguration.loadConfiguration(playersFile);

        if (!clansFile.exists()) {
            try {
                clansFile.getParentFile().mkdirs();
                clansFile.createNewFile();
            } catch (IOException ignored) {}
        }
        this.clansConfig = YamlConfiguration.loadConfiguration(clansFile);

        ranks.clear();
        ConfigurationSection sec = ranksConfig.getConfigurationSection("ranks");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                ConfigurationSection rSec = sec.getConfigurationSection(key);
                if (rSec == null) continue;
                int prio = rSec.getInt("priorita", 1);
                String pref = rSec.getString("prefisso", "&7[" + key + "]");
                int homes = rSec.getInt("max-homes", 2);
                ranks.put(key.toLowerCase(), new RankInfo(key.toLowerCase(), prio, pref, homes));
            }
        }
        if (ranks.isEmpty()) {
            ranks.put("starter", new RankInfo("starter", 1, "&7[Starter]", 2));
        }
    }

    private void generateDefaultRanks() {
        try {
            ranksFile.getParentFile().mkdirs();
            ranksFile.createNewFile();
        } catch (IOException ignored) {}

        YamlConfiguration cfg = new YamlConfiguration();
        saveRankNode(cfg, "starter", 1, "&7[Starter]", 2);
        saveRankNode(cfg, "member", 2, "&a[Membro]", 3);
        saveRankNode(cfg, "knight", 3, "&3[Cavaliere]", 4);
        saveRankNode(cfg, "vip", 4, "&e[VIP]", 6);
        saveRankNode(cfg, "mvp", 5, "&b[MVP]", 8);
        saveRankNode(cfg, "elite", 6, "&d[Elite]", 10);
        saveRankNode(cfg, "legend", 7, "&6&l[Leggenda]", 15);
        saveRankNode(cfg, "admin", 9, "&c&l[Admin]", 20);
        saveRankNode(cfg, "owner", 10, "&4&l[OWNER]", 30);

        try {
            cfg.save(ranksFile);
        } catch (IOException ignored) {}
    }

    private void saveRankNode(FileConfiguration cfg, String id, int prio, String prefix, int homes) {
        cfg.set("ranks." + id + ".priorita", prio);
        cfg.set("ranks." + id + ".prefisso", prefix);
        cfg.set("ranks." + id + ".max-homes", homes);
    }

    public void saveAll() {
        saveRanksConfig();
        savePlayersConfig();
        saveClansConfig();
    }

    public void saveRanksConfig() {
        try {
            ranksConfig.save(ranksFile);
        } catch (IOException ignored) {}
    }

    public void savePlayersConfig() {
        try {
            playersConfig.save(playersFile);
        } catch (IOException ignored) {}
    }

    public void saveClansConfig() {
        try {
            clansConfig.save(clansFile);
        } catch (IOException ignored) {}
    }

    public FileConfiguration getPlayersConfig() {
        return playersConfig;
    }

    public void ensurePlayerData(Player player) {
        String path = "players." + player.getUniqueId();
        if (!playersConfig.contains(path + ".rank")) {
            String defaultRank = plugin.getConfig().getString("rango-iniziale", "starter").toLowerCase();
            playersConfig.set(path + ".rank", ranks.containsKey(defaultRank) ? defaultRank : "starter");
        }
        playersConfig.set(path + ".name", player.getName());
        savePlayersConfig();
    }

    public boolean rankExists(String id) {
        return ranks.containsKey(id.toLowerCase());
    }

    public Set<String> getRankIds() {
        return ranks.keySet();
    }

    public RankInfo getRank(String id) {
        RankInfo r = ranks.get(id.toLowerCase());
        if (r != null) return r;
        return ranks.values().iterator().next();
    }

    public RankInfo getPlayerRank(UUID uuid) {
        String id = playersConfig.getString("players." + uuid + ".rank", "starter").toLowerCase();
        return getRank(id);
    }

    public void setPlayerRank(UUID uuid, String rankId) {
        playersConfig.set("players." + uuid + ".rank", rankId.toLowerCase());
        savePlayersConfig();
        updateAllPlayersVisuals();
    }

    public void createOrUpdateRank(String id, int priority, String prefix) {
        String cleanId = id.toLowerCase();
        int homes = Math.max(2, priority * 2);
        saveRankNode(ranksConfig, cleanId, priority, prefix, homes);
        saveRanksConfig();
        loadAll();
        updateAllPlayersVisuals();
    }

    public void setCustomPrefix(UUID uuid, String prefix) {
        playersConfig.set("players." + uuid + ".custom-prefix", prefix);
        savePlayersConfig();
        updateAllPlayersVisuals();
    }

    public String getCustomPrefix(UUID uuid) {
        return playersConfig.getString("players." + uuid + ".custom-prefix", "");
    }

    public void setCustomSuffix(UUID uuid, String suffix) {
        playersConfig.set("players." + uuid + ".custom-suffix", suffix);
        savePlayersConfig();
        updateAllPlayersVisuals();
    }

    public String getCustomSuffix(UUID uuid) {
        return playersConfig.getString("players." + uuid + ".custom-suffix", "");
    }

    // ==================== CLANS ====================

    public String getPlayerClanId(UUID uuid) {
        return playersConfig.getString("players." + uuid + ".clan", "");
    }

    public String getClanName(String clanId) {
        return clansConfig.getString("clans." + clanId + ".name", clanId);
    }

    public String getClanTag(String clanId) {
        return clansConfig.getString("clans." + clanId + ".tag", clanId.toUpperCase());
    }

    public String getClanOwner(String clanId) {
        return clansConfig.getString("clans." + clanId + ".owner", "");
    }

    public List<String> getClanMembers(String clanId) {
        return clansConfig.getStringList("clans." + clanId + ".members");
    }

    public boolean createClan(Player owner, String rawTag, String name) {
        String tag = rawTag.toUpperCase().replaceAll("[^A-Z0-9]", "");
        if (tag.length() < 2 || tag.length() > 5) return false;
        String clanId = tag.toLowerCase();
        if (clansConfig.contains("clans." + clanId)) return false;

        clansConfig.set("clans." + clanId + ".tag", tag);
        clansConfig.set("clans." + clanId + ".name", name);
        clansConfig.set("clans." + clanId + ".owner", owner.getUniqueId().toString());
        clansConfig.set("clans." + clanId + ".members", Collections.singletonList(owner.getUniqueId().toString()));
        saveClansConfig();

        playersConfig.set("players." + owner.getUniqueId() + ".clan", clanId);
        savePlayersConfig();
        updateAllPlayersVisuals();
        return true;
    }

    public void inviteToClan(UUID targetUuid, String clanId) {
        pendingClanInvites.put(targetUuid, clanId);
    }

    public boolean acceptClanInvite(Player player) {
        String clanId = pendingClanInvites.remove(player.getUniqueId());
        if (clanId == null || !clansConfig.contains("clans." + clanId)) return false;

        List<String> members = new ArrayList<>(getClanMembers(clanId));
        if (!members.contains(player.getUniqueId().toString())) {
            members.add(player.getUniqueId().toString());
        }
        clansConfig.set("clans." + clanId + ".members", members);
        saveClansConfig();

        playersConfig.set("players." + player.getUniqueId() + ".clan", clanId);
        savePlayersConfig();
        updateAllPlayersVisuals();
        return true;
    }

    public void removeMemberFromClan(UUID memberUuid, String clanId) {
        List<String> members = new ArrayList<>(getClanMembers(clanId));
        members.remove(memberUuid.toString());
        clansConfig.set("clans." + clanId + ".members", members);
        saveClansConfig();

        playersConfig.set("players." + memberUuid + ".clan", "");
        savePlayersConfig();
        updateAllPlayersVisuals();
    }

    public void disbandClan(String clanId) {
        for (String uuidStr : getClanMembers(clanId)) {
            playersConfig.set("players." + uuidStr + ".clan", "");
        }
        savePlayersConfig();
        clansConfig.set("clans." + clanId, null);
        saveClansConfig();
        updateAllPlayersVisuals();
    }

    // ==================== CHAT & SCOREBOARD ====================

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (adminSmpManager != null && adminSmpManager.isMuted(player.getUniqueId())) {
            event.setCancelled(true);
            player.sendMessage(color("&cSei stato silenziato (mutato) dallo staff e non puoi scrivere in chat."));
            return;
        }

        if (!plugin.getConfig().getBoolean("chat.abilitata", true)) return;

        RankInfo rank = getPlayerRank(player.getUniqueId());
        String customPref = getCustomPrefix(player.getUniqueId());
        String customSuff = getCustomSuffix(player.getUniqueId());
        String clanId = getPlayerClanId(player.getUniqueId());
        String clanTag = clanId.isEmpty() ? "" : "&8[&b" + getClanTag(clanId) + "&8]&r ";

        String rawFormat = plugin.getConfig().getString("chat.formato", "{clan}{rank} {prefix}&f{player}{suffix}&8: &f{message}")
                .replace("%", "%%")
                .replace("{clan}", clanTag)
                .replace("{rank}", rank.getPrefix() + "&r")
                .replace("{prefix}", customPref.isEmpty() ? "" : customPref + "&r ")
                .replace("{player}", "%1$s")
                .replace("{suffix}", customSuff.isEmpty() ? "" : " " + customSuff + "&r")
                .replace("{message}", "%2$s");

        event.setFormat(color(rawFormat));
    }

    public void updateAllPlayersVisuals() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            updatePlayerVisuals(p);
        }
    }

    @SuppressWarnings("deprecation")
    public void updatePlayerVisuals(Player player) {
        RankInfo rank = getPlayerRank(player.getUniqueId());
        String customPref = getCustomPrefix(player.getUniqueId());
        String clanId = getPlayerClanId(player.getUniqueId());
        String clanFormatted = clanId.isEmpty() ? "" : "&8[&b" + getClanTag(clanId) + "&8]&r ";
        String extraPref = customPref.isEmpty() ? "" : customPref + "&r ";

        player.setPlayerListName(color(clanFormatted + rank.getPrefix() + "&r " + extraPref + "&f" + player.getName()));
        player.setDisplayName(color(rank.getPrefix() + "&r &f" + player.getName()));

        if (!plugin.getConfig().getBoolean("scoreboard.abilitata", true)) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            return;
        }

        Scoreboard sb = Bukkit.getScoreboardManager().getNewScoreboard();
        String title = color(plugin.getConfig().getString("scoreboard.titolo", "&6&lItalyCraft"));
        Objective obj = sb.registerNewObjective("smpinfo", "dummy", title);
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        for (Player online : Bukkit.getOnlinePlayers()) {
            RankInfo oRank = getPlayerRank(online.getUniqueId());
            int sortOrder = Math.max(0, 99 - oRank.getPriority());
            String teamName = String.format("%02d_%s", sortOrder, online.getName());
            if (teamName.length() > 16) teamName = teamName.substring(0, 16);
            Team team = sb.getTeam(teamName);
            if (team == null) team = sb.registerNewTeam(teamName);
            team.setPrefix(color(oRank.getPrefix() + "&r "));
            team.setColor(ChatColor.WHITE);
            team.addEntry(online.getName());
        }

        String currency = plugin.getConfig().getString("valuta", "$");
        int kills = adminSmpManager != null ? adminSmpManager.getKills(player.getUniqueId()) : 0;
        int deaths = adminSmpManager != null ? adminSmpManager.getDeaths(player.getUniqueId()) : 0;

        List<String> lines = plugin.getConfig().getStringList("scoreboard.righe");
        int score = lines.size();
        int blankCount = 0;

        for (String raw : lines) {
            String parsed = raw
                    .replace("{player}", player.getName())
                    .replace("{rank}", rank.getPrefix() + "&r")
                    .replace("{prefix}", getCustomPrefix(player.getUniqueId()))
                    .replace("{suffix}", getCustomSuffix(player.getUniqueId()))
                    .replace("{clan}", clanId.isEmpty() ? "&7Nessuno" : "&b" + getClanTag(clanId))
                    .replace("{money}", economy.format(economy.getBalance(player.getUniqueId())))
                    .replace("{valuta}", currency)
                    .replace("{kills}", String.valueOf(kills))
                    .replace("{deaths}", String.valueOf(deaths))
                    .replace("{online}", String.valueOf(Bukkit.getOnlinePlayers().size()));

            String finalLine = color(parsed);
            if (finalLine.isEmpty()) {
                StringBuilder blanks = new StringBuilder();
                for (int i = 0; i <= blankCount; i++) blanks.append(ChatColor.RESET);
                finalLine = blanks.toString();
                blankCount++;
            }
            if (finalLine.length() > 40) {
                finalLine = finalLine.substring(0, 40);
            }
            obj.getScore(finalLine).setScore(score--);
        }

        player.setScoreboard(sb);
    }

    private String color(String text) {
        if (text == null) return "";
        Matcher matcher = HEX_PATTERN.matcher(text);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            matcher.appendReplacement(buffer, net.md_5.bungee.api.ChatColor.of("#" + hex).toString());
        }
        matcher.appendTail(buffer);
        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }
}
