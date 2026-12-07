package it.tuoserver.simpleshop;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class SmpCommands implements CommandExecutor, TabCompleter {

    private final SimpleShop plugin;
    private final RankClanManager rankClan;
    private final KitDailyManager kitDaily;
    private final AuctionManager auction;
    private final AdminSmpManager adminSmp;
    private final ConfigMenuManager configMenu;
    private final RegionManager regionManager;

    public SmpCommands(SimpleShop plugin, RankClanManager rankClan, KitDailyManager kitDaily,
                       AuctionManager auction, AdminSmpManager adminSmp, ConfigMenuManager configMenu,
                       RegionManager regionManager) {
        this.plugin = plugin;
        this.rankClan = rankClan;
        this.kitDaily = kitDaily;
        this.auction = auction;
        this.adminSmp = adminSmp;
        this.configMenu = configMenu;
        this.regionManager = regionManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();

        switch (cmd) {
            case "info":
                sendInfoHelp(sender, args);
                return true;

            case "opperms":
                if (!(sender instanceof Player)) return true;
                adminSmp.openOwnerPermissionsGui((Player) sender);
                return true;

            case "shopconfig":
                if (!(sender instanceof Player)) return true;
                Player cfgPlayer = (Player) sender;
                if (!adminSmp.hasAdminFeaturePermission(cfgPlayer, "gestisci-shop-prezzi")) {
                    cfgPlayer.sendMessage(color("&cNon hai il permesso dall'Owner per aprire /shopconfig."));
                    return true;
                }
                configMenu.openMainConfigMenu(cfgPlayer);
                return true;

            case "zone":
            case "orzone":
                if (!(sender instanceof Player)) return true;
                Player zp = (Player) sender;
                if (!adminSmp.isOwner(zp)) {
                    zp.sendMessage(color("&cSolo gli Owner configurati in config.yml possono usare questo comando."));
                    return true;
                }

                boolean isOverrideCmd = cmd.equals("orzone");

                if (label.equalsIgnoreCase("wand") || (args.length > 0 && args[0].equalsIgnoreCase("wand"))) {
                    regionManager.giveWand(zp);
                    return true;
                }

                if (args.length == 0 || args[0].equalsIgnoreCase("list") || args[0].equalsIgnoreCase("menu")) {
                    regionManager.openRegionListGui(zp, isOverrideCmd);
                    return true;
                }

                String zSub = args[0].toLowerCase();
                if (zSub.equals("create")) {
                    if (args.length < 2) {
                        zp.sendMessage(color("&cUso: /" + cmd + " create <nome>"));
                        return true;
                    }
                    regionManager.createRegionFromSelection(zp, args[1], isOverrideCmd);
                    return true;
                }

                if (zSub.equals("edit")) {
                    if (args.length < 2) {
                        zp.sendMessage(color("&cUso: /" + cmd + " edit <nome>"));
                        return true;
                    }
                    regionManager.openRegionEditGui(zp, args[1]);
                    return true;
                }

                if (zSub.equals("toggle")) {
                    if (args.length < 2) {
                        zp.sendMessage(color("&cUso: /" + cmd + " toggle <nome>"));
                        return true;
                    }
                    if (regionManager.toggleRegion(args[1])) {
                        RegionManager.ProtectedRegion r = regionManager.getRegion(args[1]);
                        zp.sendMessage(color("&6[Zone] &fProtezione per &e" + r.name + "&f: "
                                + (r.enabled ? "&a&lRIATTIVATA" : "&c&lDISATTIVATA (Ora puoi modificare la zona)")));
                    } else {
                        zp.sendMessage(color("&cZona non trovata."));
                    }
                    return true;
                }

                if (zSub.equals("delete")) {
                    if (args.length < 2) {
                        zp.sendMessage(color("&cUso: /" + cmd + " delete <nome>"));
                        return true;
                    }
                    if (regionManager.deleteRegion(args[1])) {
                        zp.sendMessage(color("&aZona &e" + args[1] + " &aeliminata definitivamente."));
                    } else {
                        zp.sendMessage(color("&cZona non trovata."));
                    }
                    return true;
                }

                zp.sendMessage(color("&6&lComandi /" + cmd + " (Solo Owner): &e/wand &7| &e/" + cmd + " create <nome> &7| &e/" + cmd + " edit <nome> &7| &e/" + cmd + " toggle <nome> &7| &e/" + cmd + " list &7| &e/" + cmd + " delete <nome>"));
                return true;

            case "setrank":
                if (sender instanceof Player && !adminSmp.hasAdminFeaturePermission((Player) sender, "gestisci-ranghi")) {
                    sender.sendMessage(color("&cL'Owner non ti ha abilitato a gestire i ranghi."));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(color("&cUso: /setrank <giocatore> <rango>"));
                    return true;
                }
                @SuppressWarnings("deprecation")
                OfflinePlayer rankTarget = Bukkit.getOfflinePlayer(args[0]);
                if (!rankTarget.hasPlayedBefore() && !rankTarget.isOnline()) {
                    sender.sendMessage(color("&cGiocatore non trovato."));
                    return true;
                }
                if (!rankClan.rankExists(args[1])) {
                    sender.sendMessage(color("&cRango inesistente! Disponibili: &e" + rankClan.getRankIds()));
                    return true;
                }
                rankClan.setPlayerRank(rankTarget.getUniqueId(), args[1]);
                sender.sendMessage(color("&aHai impostato il rango di &e" + rankTarget.getName() + " &aa &e" + args[1] + "&a."));
                return true;

            case "createrank":
                if (sender instanceof Player && !adminSmp.hasAdminFeaturePermission((Player) sender, "gestisci-ranghi")) {
                    sender.sendMessage(color("&cL'Owner non ti ha abilitato a creare ranghi."));
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage(color("&cUso: /createrank <nome> <priorita 1-10> <prefisso_colorato>"));
                    return true;
                }
                int priority;
                try {
                    priority = Integer.parseInt(args[1]);
                } catch (NumberFormatException e) {
                    sender.sendMessage(color("&cLa priorità deve essere un numero (es. 5)."));
                    return true;
                }
                StringBuilder rankPref = new StringBuilder();
                for (int i = 2; i < args.length; i++) {
                    rankPref.append(args[i]).append(i < args.length - 1 ? " " : "");
                }
                rankClan.createOrUpdateRank(args[0], priority, rankPref.toString());
                sender.sendMessage(color("&aRango &e" + args[0] + " &acreato con prefisso " + rankPref + "&a!"));
                return true;

            case "prefix":
            case "suffix":
                if (sender instanceof Player && !adminSmp.hasAdminFeaturePermission((Player) sender, "gestisci-ranghi")) {
                    sender.sendMessage(color("&cL'Owner non ti ha abilitato a modificare prefissi/suffissi."));
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage(color("&cUso: /" + cmd + " <set|clear> <giocatore> [testo_colorato]"));
                    return true;
                }
                @SuppressWarnings("deprecation")
                OfflinePlayer psTarget = Bukkit.getOfflinePlayer(args[1]);
                if (!psTarget.hasPlayedBefore() && !psTarget.isOnline()) {
                    sender.sendMessage(color("&cGiocatore non trovato."));
                    return true;
                }
                if (args[0].equalsIgnoreCase("clear")) {
                    if (cmd.equals("prefix")) rankClan.setCustomPrefix(psTarget.getUniqueId(), "");
                    else rankClan.setCustomSuffix(psTarget.getUniqueId(), "");
                    sender.sendMessage(color("&aRimosso " + cmd + " di &e" + psTarget.getName() + "&a."));
                    return true;
                }
                if (args[0].equalsIgnoreCase("set") && args.length >= 3) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 2; i < args.length; i++) {
                        sb.append(args[i]).append(i < args.length - 1 ? " " : "");
                    }
                    if (cmd.equals("prefix")) rankClan.setCustomPrefix(psTarget.getUniqueId(), sb.toString());
                    else rankClan.setCustomSuffix(psTarget.getUniqueId(), sb.toString());
                    sender.sendMessage(color("&aImpostato " + cmd + " di &e" + psTarget.getName() + " &aa: " + sb));
                    return true;
                }
                sender.sendMessage(color("&cUso: /" + cmd + " <set|clear> <giocatore> [testo]"));
                return true;

            case "clan":
                if (!(sender instanceof Player)) return true;
                Player p = (Player) sender;
                if (args.length == 0) {
                    p.sendMessage(color("&6&lComandi Clan: &e/clan create <tag> <nome> &7| &e/clan invite <player> &7| &e/clan accept &7| &e/clan leave &7| &e/clan kick <player> &7| &e/clan info &7| &e/cc <msg>"));
                    return true;
                }
                String sub = args[0].toLowerCase();
                String currentClan = rankClan.getPlayerClanId(p.getUniqueId());

                if (sub.equals("create")) {
                    if (!currentClan.isEmpty()) {
                        p.sendMessage(color("&cFai già parte di un clan! Esci prima con /clan leave."));
                        return true;
                    }
                    if (args.length < 3) {
                        p.sendMessage(color("&cUso: /clan create <TAG_2-5_LETTERE> <NomeClan>"));
                        return true;
                    }
                    if (rankClan.createClan(p, args[1], args[2])) {
                        p.sendMessage(color("&aHai fondato il clan &b" + args[2] + " &8[&e" + args[1] + "&8]&a!"));
                    } else {
                        p.sendMessage(color("&cTag non valida (2-5 lettere) o già esistente!"));
                    }
                    return true;
                }

                if (sub.equals("invite")) {
                    if (currentClan.isEmpty() || !rankClan.getClanOwner(currentClan).equals(p.getUniqueId().toString())) {
                        p.sendMessage(color("&cSolo il capo di un clan può invitare giocatori."));
                        return true;
                    }
                    if (args.length < 2) {
                        p.sendMessage(color("&cUso: /clan invite <giocatore>"));
                        return true;
                    }
                    Player invited = Bukkit.getPlayerExact(args[1]);
                    if (invited == null) {
                        p.sendMessage(color("&cGiocatore non online."));
                        return true;
                    }
                    rankClan.inviteToClan(invited.getUniqueId(), currentClan);
                    p.sendMessage(color("&aHai invitato &e" + invited.getName() + " &anel clan!"));
                    invited.sendMessage(color("&b" + p.getName() + " &ati ha invitato nel clan &e" + rankClan.getClanName(currentClan) + "&a! Scrivi &e/clan accept &aper entrare."));
                    return true;
                }

                if (sub.equals("accept")) {
                    if (!currentClan.isEmpty()) {
                        p.sendMessage(color("&cFai già parte di un clan."));
                        return true;
                    }
                    if (rankClan.acceptClanInvite(p)) {
                        p.sendMessage(color("&aSei entrato nel clan &b" + rankClan.getClanName(rankClan.getPlayerClanId(p.getUniqueId())) + "&a!"));
                    } else {
                        p.sendMessage(color("&cNon hai nessun invito valido."));
                    }
                    return true;
                }

                if (sub.equals("leave")) {
                    if (currentClan.isEmpty()) {
                        p.sendMessage(color("&cNon sei in nessun clan."));
                        return true;
                    }
                    if (rankClan.getClanOwner(currentClan).equals(p.getUniqueId().toString())) {
                        rankClan.disbandClan(currentClan);
                        p.sendMessage(color("&cEssendo il capo, il clan è stato sciolto."));
                    } else {
                        rankClan.removeMemberFromClan(p.getUniqueId(), currentClan);
                        p.sendMessage(color("&eSei uscito dal clan."));
                    }
                    return true;
                }

                if (sub.equals("kick")) {
                    if (currentClan.isEmpty() || !rankClan.getClanOwner(currentClan).equals(p.getUniqueId().toString())) {
                        p.sendMessage(color("&cSolo il capo del clan può espellere membri."));
                        return true;
                    }
                    if (args.length < 2) {
                        p.sendMessage(color("&cUso: /clan kick <giocatore>"));
                        return true;
                    }
                    @SuppressWarnings("deprecation")
                    OfflinePlayer kickTarget = Bukkit.getOfflinePlayer(args[1]);
                    if (!rankClan.getClanMembers(currentClan).contains(kickTarget.getUniqueId().toString())) {
                        p.sendMessage(color("&cQuesto giocatore non è nel tuo clan."));
                        return true;
                    }
                    rankClan.removeMemberFromClan(kickTarget.getUniqueId(), currentClan);
                    p.sendMessage(color("&aHai espulso &e" + kickTarget.getName() + " &adal clan."));
                    return true;
                }

                if (sub.equals("info")) {
                    if (currentClan.isEmpty()) {
                        p.sendMessage(color("&cNon sei in nessun clan."));
                        return true;
                    }
                    p.sendMessage(color("&6&l=== CLAN: " + rankClan.getClanName(currentClan) + " [" + rankClan.getClanTag(currentClan) + "] ==="));
                    p.sendMessage(color("&7Membri totali: &e" + rankClan.getClanMembers(currentClan).size()));
                    return true;
                }
                return true;

            case "cc":
                if (!(sender instanceof Player)) return true;
                Player ccPlayer = (Player) sender;
                String ccClan = rankClan.getPlayerClanId(ccPlayer.getUniqueId());
                if (ccClan.isEmpty()) {
                    ccPlayer.sendMessage(color("&cNon fai parte di nessun clan."));
                    return true;
                }
                if (args.length == 0) {
                    ccPlayer.sendMessage(color("&cUso: /cc <messaggio>"));
                    return true;
                }
                StringBuilder ccMsg = new StringBuilder();
                for (int i = 0; i < args.length; i++) ccMsg.append(args[i]).append(" ");
                String formattedCc = color("&b&l[CLAN] &e" + ccPlayer.getName() + "&8: &f" + ccMsg.toString().trim());
                for (String memberUuidStr : rankClan.getClanMembers(ccClan)) {
                    Player m = Bukkit.getPlayer(UUID.fromString(memberUuidStr));
                    if (m != null) m.sendMessage(formattedCc);
                }
                return true;

            case "kit":
                if (!(sender instanceof Player)) return true;
                Player kitPlayer = (Player) sender;
                if (args.length == 0) kitDaily.openKitGui(kitPlayer);
                else kitDaily.claimKit(kitPlayer, args[0]);
                return true;

            case "daily":
                if (!(sender instanceof Player)) return true;
                kitDaily.openDailyGui((Player) sender);
                return true;

            case "ah":
                if (!(sender instanceof Player)) return true;
                Player ahPlayer = (Player) sender;
                if (args.length >= 2 && args[0].equalsIgnoreCase("sell")) {
                    try {
                        double price = Double.parseDouble(args[1]);
                        auction.listHandItem(ahPlayer, price);
                    } catch (NumberFormatException e) {
                        ahPlayer.sendMessage(color("&cInserisci un prezzo valido! Esempio: /ah sell 250"));
                    }
                } else {
                    auction.openAuctionGui(ahPlayer, 0);
                }
                return true;

            case "admin":
                if (!(sender instanceof Player)) return true;
                adminSmp.openAdminMain((Player) sender);
                return true;

            case "stats":
                OfflinePlayer statTarget;
                if (args.length == 0) {
                    if (!(sender instanceof Player)) return true;
                    statTarget = (Player) sender;
                } else {
                    @SuppressWarnings("deprecation")
                    OfflinePlayer off = Bukkit.getOfflinePlayer(args[0]);
                    statTarget = off;
                }
                UUID sUuid = statTarget.getUniqueId();
                int kills = adminSmp.getKills(sUuid);
                int deaths = adminSmp.getDeaths(sUuid);
                double kd = deaths == 0 ? kills : Math.round(((double) kills / deaths) * 100.0) / 100.0;
                sender.sendMessage(color("&6&l=== STATISTICHE DI " + (statTarget.getName() != null ? statTarget.getName().toUpperCase() : args[0]) + " ==="));
                sender.sendMessage(color("&7Rango: " + rankClan.getPlayerRank(sUuid).getPrefix()));
                sender.sendMessage(color("&7Uccisioni: &c" + kills + " &8| &7Morti: &f" + deaths + " &8| &7K/D: &e" + kd));
                sender.sendMessage(color("&7Blocchi scavati: &a" + adminSmp.getBlocksBroken(sUuid)));
                return true;

            case "rules":
                for (String line : plugin.getConfig().getStringList("regole")) {
                    sender.sendMessage(color(line));
                }
                return true;

            case "setspawn":
                if (!(sender instanceof Player)) return true;
                if (!adminSmp.hasAdminFeaturePermission((Player) sender, "gestisci-spawn-warp")) {
                    sender.sendMessage(color("&cL'Owner non ti ha abilitato a impostare lo spawn."));
                    return true;
                }
                adminSmp.setSpawn(((Player) sender).getLocation());
                sender.sendMessage(color("&aSpawn del server impostato!"));
                return true;

            case "spawn":
                if (!(sender instanceof Player)) return true;
                Location spawn = adminSmp.getSpawn();
                if (spawn == null) {
                    sender.sendMessage(color("&cLo spawn non è ancora stato impostato."));
                } else {
                    ((Player) sender).teleport(spawn);
                    sender.sendMessage(color("&aTeletrasportato allo spawn!"));
                }
                return true;

            case "setwarp":
                if (!(sender instanceof Player)) return true;
                if (!adminSmp.hasAdminFeaturePermission((Player) sender, "gestisci-spawn-warp")) {
                    sender.sendMessage(color("&cL'Owner non ti ha abilitato a creare warp."));
                    return true;
                }
                if (args.length < 1) {
                    sender.sendMessage(color("&cUso: /setwarp <nome>"));
                    return true;
                }
                adminSmp.setWarp(args[0], ((Player) sender).getLocation());
                sender.sendMessage(color("&aWarp &e" + args[0].toLowerCase() + " &aimpostato!"));
                return true;

            case "delwarp":
                if (!(sender instanceof Player)) return true;
                if (!adminSmp.hasAdminFeaturePermission((Player) sender, "gestisci-spawn-warp")) {
                    sender.sendMessage(color("&cL'Owner non ti ha abilitato a eliminare warp."));
                    return true;
                }
                if (args.length < 1) {
                    sender.sendMessage(color("&cUso: /delwarp <nome>"));
                    return true;
                }
                if (adminSmp.deleteWarp(args[0])) {
                    sender.sendMessage(color("&aWarp &e" + args[0].toLowerCase() + " &aeliminato."));
                } else {
                    sender.sendMessage(color("&cWarp non trovato."));
                }
                return true;

            case "warps":
                sender.sendMessage(color("&6&lWarp disponibili: &e" + adminSmp.getWarpNames()));
                return true;

            case "warp":
                if (!(sender instanceof Player)) return true;
                Player wp = (Player) sender;
                if (args.length < 1) {
                    wp.sendMessage(color("&6&lWarp disponibili: &e" + adminSmp.getWarpNames() + " &7(Usa /warp <nome>)"));
                    return true;
                }
                Location wLoc = adminSmp.getWarp(args[0]);
                if (wLoc == null) {
                    wp.sendMessage(color("&cWarp non trovato! Disponibili: &e" + adminSmp.getWarpNames()));
                } else {
                    wp.teleport(wLoc);
                    wp.sendMessage(color("&aTeletrasportato al warp &e" + args[0].toLowerCase() + "&a!"));
                }
                return true;

            case "back":
                if (!(sender instanceof Player)) return true;
                Player bp = (Player) sender;
                Location lastLoc = adminSmp.getLastLocation(bp.getUniqueId());
                if (lastLoc == null) {
                    bp.sendMessage(color("&cNessuna posizione precedente salvata."));
                } else {
                    bp.teleport(lastLoc);
                    bp.sendMessage(color("&aTornato alla tua posizione precedente!"));
                }
                return true;

            case "homes":
                if (!(sender instanceof Player)) return true;
                Player hListP = (Player) sender;
                hListP.sendMessage(color("&6&lLe tue case: &e" + adminSmp.getHomeNames(hListP.getUniqueId())));
                return true;

            case "sethome":
                if (!(sender instanceof Player)) return true;
                Player hp = (Player) sender;
                String hName = args.length > 0 ? args[0].toLowerCase() : "home";
                int maxHomes = rankClan.getPlayerRank(hp.getUniqueId()).getMaxHomes();
                Set<String> currentHomes = adminSmp.getHomeNames(hp.getUniqueId());
                if (!currentHomes.contains(hName) && currentHomes.size() >= maxHomes) {
                    hp.sendMessage(color("&cIl tuo rango permette massimo &e" + maxHomes + " &ccase!"));
                    return true;
                }
                adminSmp.setHome(hp.getUniqueId(), hName, hp.getLocation());
                hp.sendMessage(color("&aCasa &e" + hName + " &aimpostata!"));
                return true;

            case "home":
                if (!(sender instanceof Player)) return true;
                Player homePlayer = (Player) sender;
                String targetHome = args.length > 0 ? args[0].toLowerCase() : "home";
                Location homeLoc = adminSmp.getHome(homePlayer.getUniqueId(), targetHome);
                if (homeLoc == null) {
                    homePlayer.sendMessage(color("&cCasa non trovata! Le tue case: &e" + adminSmp.getHomeNames(homePlayer.getUniqueId())));
                } else {
                    homePlayer.teleport(homeLoc);
                    homePlayer.sendMessage(color("&aTeletrasportato a casa &e" + targetHome + "&a!"));
                }
                return true;

            case "delhome":
                if (!(sender instanceof Player)) return true;
                Player dhPlayer = (Player) sender;
                String delName = args.length > 0 ? args[0].toLowerCase() : "home";
                if (adminSmp.deleteHome(dhPlayer.getUniqueId(), delName)) {
                    dhPlayer.sendMessage(color("&aCasa &e" + delName + " &aeliminata."));
                } else {
                    dhPlayer.sendMessage(color("&cCasa non trovata."));
                }
                return true;

            case "tpa":
                if (!(sender instanceof Player) || args.length < 1) return true;
                Player tpaSender = (Player) sender;
                Player tpaTarget = Bukkit.getPlayerExact(args[0]);
                if (tpaTarget == null || tpaTarget.equals(tpaSender)) {
                    tpaSender.sendMessage(color("&cGiocatore non valido."));
                    return true;
                }
                adminSmp.sendTpa(tpaSender, tpaTarget);
                tpaSender.sendMessage(color("&aRichiesta di teletrasporto inviata a &e" + tpaTarget.getName() + "&a."));
                tpaTarget.sendMessage(color("&e" + tpaSender.getName() + " &avuole teletrasportarsi da te! Scrivi &e/tpaccept &ao &e/tpdeny&a."));
                return true;

            case "tpaccept":
                if (!(sender instanceof Player)) return true;
                Player accPlayer = (Player) sender;
                UUID reqUuid = adminSmp.getTpaRequester(accPlayer.getUniqueId());
                Player requester = reqUuid != null ? Bukkit.getPlayer(reqUuid) : null;
                if (requester == null) {
                    accPlayer.sendMessage(color("&cNessuna richiesta di teletrasporto in sospeso."));
                } else {
                    requester.teleport(accPlayer.getLocation());
                    requester.sendMessage(color("&aTeletrasportato da &e" + accPlayer.getName() + "&a!"));
                    accPlayer.sendMessage(color("&aHai accettato la richiesta di &e" + requester.getName() + "&a."));
                }
                return true;

            case "tpdeny":
                if (!(sender instanceof Player)) return true;
                adminSmp.getTpaRequester(((Player) sender).getUniqueId());
                sender.sendMessage(color("&cRichiesta di teletrasporto rifiutata."));
                return true;

            case "ec":
                if (!(sender instanceof Player)) return true;
                Player ecPlayer = (Player) sender;
                ecPlayer.openInventory(ecPlayer.getEnderChest());
                return true;

            case "craft":
                if (!(sender instanceof Player)) return true;
                ((Player) sender).openWorkbench(null, true);
                return true;

            case "trash":
                if (!(sender instanceof Player)) return true;
                ((Player) sender).openInventory(Bukkit.createInventory(null, 27, color("&8&lCestino (Chiudi per eliminare)")));
                return true;

            case "heal":
                if (!(sender instanceof Player)) return true;
                Player healSender = (Player) sender;
                if (!adminSmp.hasAdminFeaturePermission(healSender, "moderazione")) {
                    healSender.sendMessage(color("&cL'Owner non ti ha abilitato a usare /heal."));
                    return true;
                }
                Player healTarget = args.length > 0 ? Bukkit.getPlayerExact(args[0]) : healSender;
                if (healTarget == null) {
                    healSender.sendMessage(color("&cGiocatore non online."));
                    return true;
                }
                healTarget.setHealth(20.0);
                healTarget.setFireTicks(0);
                healSender.sendMessage(color("&aHai curato &e" + healTarget.getName() + "&a."));
                return true;

            case "feed":
                if (!(sender instanceof Player)) return true;
                Player feedSender = (Player) sender;
                if (!adminSmp.hasAdminFeaturePermission(feedSender, "moderazione")) {
                    feedSender.sendMessage(color("&cL'Owner non ti ha abilitato a usare /feed."));
                    return true;
                }
                Player feedTarget = args.length > 0 ? Bukkit.getPlayerExact(args[0]) : feedSender;
                if (feedTarget == null) {
                    feedSender.sendMessage(color("&cGiocatore non online."));
                    return true;
                }
                feedTarget.setFoodLevel(20);
                feedTarget.setSaturation(20f);
                feedSender.sendMessage(color("&aHai saziato &e" + feedTarget.getName() + "&a."));
                return true;

            case "gm":
                if (!(sender instanceof Player)) return true;
                Player gmSender = (Player) sender;
                if (!adminSmp.hasAdminFeaturePermission(gmSender, "modalita-gioco")) {
                    gmSender.sendMessage(color("&cL'Owner non ti ha abilitato a cambiare gamemode."));
                    return true;
                }
                if (args.length < 1) {
                    gmSender.sendMessage(color("&cUso: /gm <0|1|2|3|s|c|a|sp> [giocatore]"));
                    return true;
                }
                GameMode mode = parseGameMode(args[0]);
                if (mode == null) {
                    gmSender.sendMessage(color("&cModalità non valida! Usa 0, 1, 2, 3 o s, c, a, sp."));
                    return true;
                }
                Player gmTarget = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : gmSender;
                if (gmTarget == null) {
                    gmSender.sendMessage(color("&cGiocatore non online."));
                    return true;
                }
                gmTarget.setGameMode(mode);
                gmSender.sendMessage(color("&aModalità di &e" + gmTarget.getName() + " &aimpostata su &e" + mode.name() + "&a."));
                return true;

            case "fly":
                if (!(sender instanceof Player)) return true;
                Player flySender = (Player) sender;
                if (!adminSmp.hasAdminFeaturePermission(flySender, "modalita-gioco")) {
                    flySender.sendMessage(color("&cL'Owner non ti ha abilitato a usare /fly."));
                    return true;
                }
                Player flyTarget = args.length > 0 ? Bukkit.getPlayerExact(args[0]) : flySender;
                if (flyTarget == null) {
                    flySender.sendMessage(color("&cGiocatore non online."));
                    return true;
                }
                boolean nextFly = !flyTarget.getAllowFlight();
                flyTarget.setAllowFlight(nextFly);
                flyTarget.setFlying(nextFly);
                flySender.sendMessage(color("&aVolo per &e" + flyTarget.getName() + "&a: " + (nextFly ? "&aATTIVO" : "&cDISATTIVO")));
                return true;

            case "broadcast":
                if (sender instanceof Player && !adminSmp.hasAdminFeaturePermission((Player) sender, "annunci-globali")) {
                    sender.sendMessage(color("&cL'Owner non ti ha abilitato a inviare annunci."));
                    return true;
                }
                if (args.length < 1) {
                    sender.sendMessage(color("&cUso: /broadcast <messaggio>"));
                    return true;
                }
                StringBuilder bcMsg = new StringBuilder();
                for (String a : args) bcMsg.append(a).append(" ");
                Bukkit.broadcastMessage(color("&4&l[ANNUNCIO] &f" + bcMsg.toString().trim()));
                return true;

            case "invsee":
                if (!(sender instanceof Player)) return true;
                Player invSender = (Player) sender;
                if (!adminSmp.hasAdminFeaturePermission(invSender, "moderazione")) {
                    invSender.sendMessage(color("&cL'Owner non ti ha abilitato a usare /invsee."));
                    return true;
                }
                if (args.length < 1) {
                    invSender.sendMessage(color("&cUso: /invsee <giocatore>"));
                    return true;
                }
                Player invTarget = Bukkit.getPlayerExact(args[0]);
                if (invTarget == null) {
                    invSender.sendMessage(color("&cGiocatore non online."));
                    return true;
                }
                invSender.openInventory(invTarget.getInventory());
                return true;

            case "mute":
            case "unmute":
                if (sender instanceof Player && !adminSmp.hasAdminFeaturePermission((Player) sender, "moderazione")) {
                    sender.sendMessage(color("&cL'Owner non ti ha abilitato a mutare giocatori."));
                    return true;
                }
                if (args.length < 1) {
                    sender.sendMessage(color("&cUso: /" + cmd + " <giocatore>"));
                    return true;
                }
                Player muteTarget = Bukkit.getPlayerExact(args[0]);
                if (muteTarget == null) {
                    sender.sendMessage(color("&cGiocatore non online."));
                    return true;
                }
                boolean muteState = cmd.equals("mute");
                adminSmp.setMuted(muteTarget.getUniqueId(), muteState);
                sender.sendMessage(color(muteState
                        ? "&cHai mutato &e" + muteTarget.getName() + "&c."
                        : "&aHai smutato &e" + muteTarget.getName() + "&a."));
                return true;

            case "day":
            case "sun":
                if (!(sender instanceof Player)) return true;
                Player wSender = (Player) sender;
                if (!adminSmp.hasAdminFeaturePermission(wSender, "gestisci-mondo")) {
                    wSender.sendMessage(color("&cL'Owner non ti ha abilitato a cambiare tempo/meteo."));
                    return true;
                }
                World world = wSender.getWorld();
                if (cmd.equals("day")) {
                    world.setTime(1000L);
                    wSender.sendMessage(color("&aOrario impostato su Giorno!"));
                } else {
                    world.setStorm(false);
                    world.setThundering(false);
                    wSender.sendMessage(color("&aMeteo impostato su Sereno!"));
                }
                return true;
        }
        return false;
    }

    private GameMode parseGameMode(String arg) {
        switch (arg.toLowerCase()) {
            case "0":
            case "s":
            case "survival":
                return GameMode.SURVIVAL;
            case "1":
            case "c":
            case "creative":
                return GameMode.CREATIVE;
            case "2":
            case "a":
            case "adventure":
                return GameMode.ADVENTURE;
            case "3":
            case "sp":
            case "spectator":
                return GameMode.SPECTATOR;
            default:
                return null;
        }
    }

    private void sendInfoHelp(CommandSender sender, String[] args) {
        String section = args.length > 0 ? args[0].toLowerCase() : "1";

        if (section.equals("admin")) {
            sender.sendMessage(color("&4&l=== GUIDA COMANDI OWNER / ADMIN / STAFF ==="));
            sender.sendMessage(color("&e/opperms &8- &fConfigura cosa possono fare OP e Admin (Solo Owner)."));
            sender.sendMessage(color("&e/wand &8| &e/zone &8| &e/orzone &8- &fZone protette e zone override (Solo Owner)."));
            sender.sendMessage(color("&e/shopconfig &8- &fMenu prezzi, sconti shop e lista Owner."));
            sender.sendMessage(color("&e/admin &8- &fPannello admin rapido (cura, TP, giorno, permessi)."));
            sender.sendMessage(color("&e/setrank &8| &e/createrank &8| &e/prefix &8| &e/suffix &8- &fGestione ranghi."));
            sender.sendMessage(color("&e/setspawn &8| &e/setwarp &8| &e/delwarp &8- &fImposta spawn e warp."));
            sender.sendMessage(color("&e/gm &8| &e/fly &8| &e/heal &8| &e/feed &8| &e/invsee &8| &e/mute &8| &e/bc &8- &fStrumenti staff."));
            return;
        }

        if (section.equals("2")) {
            sender.sendMessage(color("&6&l=== GUIDA COMANDI SMP (Pag. 2/2) ==="));
            sender.sendMessage(color("&e/clan &8| &e/cc <msg> &8- &fCrea un clan e chatta con i membri."));
            sender.sendMessage(color("&e/sethome &8| &e/home &8| &e/delhome &8| &e/homes &8- &fGestisci le tue case."));
            sender.sendMessage(color("&e/spawn &8| &e/warp [nome] &8| &e/back &8- &fSpawn, warp e torna indietro."));
            sender.sendMessage(color("&e/tpa <giocatore> &8| &e/tpaccept &8| &e/tpdeny &8- &fTeletrasporto tra giocatori."));
            sender.sendMessage(color("&e/ec &8| &e/craft &8| &e/trash &8- &fEnder Chest, Banco da Lavoro e Cestino portatili."));
            sender.sendMessage(color("&7Scrivi &e/info 1 &7per shop/kit o &e/info admin &7per i comandi staff."));
            return;
        }

        sender.sendMessage(color("&6&l=== GUIDA COMANDI SMP (Pag. 1/2) ==="));
        sender.sendMessage(color("&e/shop [cerca] &8- &fApre il negozio del server o cerca un oggetto."));
        sender.sendMessage(color("&e/sell [hand|all] &8- &fVende gli oggetti in mano o nell'inventario."));
        sender.sendMessage(color("&e/ah &8| &e/ah sell <prezzo> &8- &fCasa d'Aste tra giocatori."));
        sender.sendMessage(color("&e/soldi [giocatore] &8| &e/paga <giocatore> <importo> &8- &fEconomia."));
        sender.sendMessage(color("&e/kit [nome] &8| &e/daily &8- &fKit del tuo rango e ricompensa giornaliera."));
        sender.sendMessage(color("&e/stats [giocatore] &8| &e/rules &8- &fStatistiche e regolamento."));
        sender.sendMessage(color("&7Scrivi &e/info 2 &7per clan/warp/essentials o &e/info admin &7per comandi staff."));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String cmd = command.getName().toLowerCase();
        List<String> list = new ArrayList<>();

        if (cmd.equals("info") && args.length == 1) {
            list.addAll(Arrays.asList("1", "2", "admin"));
        } else if ((cmd.equals("zone") || cmd.equals("orzone")) && sender instanceof Player && adminSmp.isOwner((Player) sender)) {
            if (args.length == 1) {
                list.addAll(Arrays.asList("wand", "create", "edit", "toggle", "list", "delete"));
            } else if (args.length == 2 && (args[0].equalsIgnoreCase("edit") || args[0].equalsIgnoreCase("toggle") || args[0].equalsIgnoreCase("delete"))) {
                for (RegionManager.ProtectedRegion r : regionManager.getRegions()) {
                    if (r.name.startsWith(args[1].toLowerCase())) list.add(r.name);
                }
            }
        } else if ((cmd.equals("warp") || cmd.equals("delwarp")) && args.length == 1) {
            for (String w : adminSmp.getWarpNames()) {
                if (w.startsWith(args[0].toLowerCase())) list.add(w);
            }
        } else if (cmd.equals("gm")) {
            if (args.length == 1) list.addAll(Arrays.asList("survival", "creative", "adventure", "spectator"));
            else if (args.length == 2) addOnlinePlayers(list, args[1]);
        } else if (cmd.equals("setrank")) {
            if (args.length == 1) addOnlinePlayers(list, args[0]);
            else if (args.length == 2) list.addAll(rankClan.getRankIds());
        } else if (cmd.equals("prefix") || cmd.equals("suffix")) {
            if (args.length == 1) list.addAll(Arrays.asList("set", "clear"));
            else if (args.length == 2) addOnlinePlayers(list, args[1]);
        } else if (cmd.equals("clan") && args.length == 1) {
            list.addAll(Arrays.asList("create", "invite", "accept", "leave", "kick", "info"));
        } else if (cmd.equals("kit") && args.length == 1) {
            list.addAll(kitDaily.getKitIds());
        } else if (cmd.equals("ah") && args.length == 1) {
            list.add("sell");
        } else if ((cmd.equals("stats") || cmd.equals("tpa") || cmd.equals("heal") || cmd.equals("feed")
                || cmd.equals("fly") || cmd.equals("invsee") || cmd.equals("mute") || cmd.equals("unmute")) && args.length == 1) {
            addOnlinePlayers(list, args[0]);
        }
        return list;
    }

    private void addOnlinePlayers(List<String> list, String prefix) {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getName().toLowerCase().startsWith(prefix.toLowerCase())) {
                list.add(p.getName());
            }
        }
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }
}
