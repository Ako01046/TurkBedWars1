package tr.bedwars;

import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Bed;
import org.bukkit.command.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.*;

public class TurkBedWars extends JavaPlugin implements CommandExecutor, Listener {

    private final Map<String, Arena> arenalar = new HashMap<>();
    private final Map<UUID, String> seciliEfekt = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getCommand("bw").setExecutor(this);
        getCommand("market").setExecutor(this);
        Bukkit.getPluginManager().registerEvents(this, this);
        arenalariYukle();
        jeneratorDongusu();
    }

    @Override
    public void onDisable() {
        arenalariKaydet();
        for (Arena a : arenalar.values()) a.haritayiSifirla();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String... args) {
        if (!(sender instanceof Player p)) return true;
        List<String> argList = Arrays.asList(args);

        if (cmd.getName().equalsIgnoreCase("market")) {
            if (getOyuncuArenasi(p) != null) marketAc(p);
            return true;
        }
        if (argList.isEmpty()) {
            p.sendMessage("§c/bw olustur, lobi, takim, jenerator, marketkoy, katil, ayril, baslat, efekt");
            return true;
        }

        String alt = argList.get(0).toLowerCase();
        if (alt.equals("olustur") && p.hasPermission("bedwars.admin") && argList.size() >= 2) {
            arenalar.put(argList.get(1).toLowerCase(), new Arena(argList.get(1)));
            arenalariKaydet();
            p.sendMessage("§aArena olusturuldu: " + argList.get(1));
        } else if (alt.equals("lobi") && p.hasPermission("bedwars.admin") && argList.size() >= 2) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a != null) { a.beklemeLobisi = p.getLocation(); arenalariKaydet(); p.sendMessage("§aLobi ayarlandi!"); }
        } else if (alt.equals("takim") && p.hasPermission("bedwars.admin") && argList.size() >= 4) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a == null) return true;
            Takim t = a.takimlar.get(argList.get(2).toLowerCase());
            if (t == null) return true;
            if (argList.get(3).equalsIgnoreCase("dogus")) { t.dogus = p.getLocation(); p.sendMessage("§aDogus ayarlandi!"); }
            if (argList.get(3).equalsIgnoreCase("yatak")) { t.yatak = p.getLocation().getBlock().getLocation(); p.sendMessage("§aYatak ayarlandi!"); }
            arenalariKaydet();
        } else if (alt.equals("jenerator") && p.hasPermission("bedwars.admin") && argList.size() >= 3) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a != null) { a.jeneratorler.add(new Jenerator(argList.get(2).toLowerCase(), p.getLocation())); arenalariKaydet(); p.sendMessage("§aJenerator eklendi!"); }
        } else if (alt.equals("marketkoy") && p.hasPermission("bedwars.admin")) {
            Villager v = (Villager) p.getWorld().spawnEntity(p.getLocation(), EntityType.VILLAGER);
            v.setCustomName("§6§lESYA MARKETI"); v.setCustomNameVisible(true); v.setAI(false); v.setInvulnerable(true);
        } else if (alt.equals("efekt")) efektMenusuAc(p);
        else if (alt.equals("katil") && argList.size() >= 2) {
            Arena a = arenalar.get(argList.get(1).toLowerCase());
            if (a != null) a.oyuncuKatil(p);
        } else if (alt.equals("ayril")) {
            Arena a = getOyuncuArenasi(p);
            if (a != null) a.oyuncuAyril(p);
        } else if (alt.equals("baslat") && p.hasPermission("bedwars.admin")) {
            Arena a = getOyuncuArenasi(p);
            if (a != null) a.oyunuBaslat();
        }
        return true;
    }
    private void marketAc(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, "§8BedWars Market");
        inv.setItem(10, urun(Material.WHITE_WOOL, 16, "§f16x Yun", "§74 Demir"));
        inv.setItem(11, urun(Material.END_STONE, 12, "§e12x End Tasi", "§724 Demir"));
        inv.setItem(12, urun(Material.STONE_SWORD, 1, "§7Tas Kilic", "§710 Demir"));
        inv.setItem(13, urun(Material.IRON_SWORD, 1, "§fDemir Kilic", "§77 Altin"));
        inv.setItem(14, urun(Material.GOLDEN_APPLE, 1, "§6Altin Elma", "§73 Altin"));
        inv.setItem(15, urun(Material.FIRE_CHARGE, 1, "§cAtes Topu", "§740 Demir"));
        inv.setItem(16, urun(Material.EGG, 1, "§bKopru Yumurtasi", "§72 Zumrut"));
        inv.setItem(22, urun(Material.TNT, 1, "§4TNT", "§74 Altin"));
        p.openInventory(inv);
    }

    private void efektMenusuAc(Player p) {
        Inventory inv = Bukkit.createInventory(null, 27, "§8Final Kill Efektleri");
        inv.setItem(11, urun(Material.NETHER_STAR, 1, "§bSimsek", "§aSec"));
        inv.setItem(13, urun(Material.REDSTONE_BLOCK, 1, "§4Kan Patlamasi", "§aSec"));
        inv.setItem(15, urun(Material.TOTEM_OF_UNDYING, 1, "§eTotem", "§aSec"));
        p.openInventory(inv);
    }

    private ItemStack urun(Material mat, int m, String ad, String lore) {
        ItemStack i = new ItemStack(mat, m);
        ItemMeta meta = i.getItemMeta();
        meta.setDisplayName(ad);
        meta.setLore(List.of(lore));
        i.setItemMeta(meta);
        return i;
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String b = e.getView().getTitle();
        if (b.equals("§8Final Kill Efektleri")) {
            e.setCancelled(true);
            if (e.getSlot() == 11) { seciliEfekt.put(p.getUniqueId(), "simsek"); p.sendMessage("§aSimsek secildi!"); p.closeInventory(); }
            if (e.getSlot() == 13) { seciliEfekt.put(p.getUniqueId(), "kan"); p.sendMessage("§aKan secildi!"); p.closeInventory(); }
            if (e.getSlot() == 15) { seciliEfekt.put(p.getUniqueId(), "totem"); p.sendMessage("§aTotem secildi!"); p.closeInventory(); }
        } else if (b.equals("§8BedWars Market")) {
            e.setCancelled(true);
            Arena a = getOyuncuArenasi(p);
            if (a == null) return;
            Takim t = a.getOyuncuTakimi(p);
            Material yun = (t != null) ? t.yun : Material.WHITE_WOOL;
            switch (e.getSlot()) {
                case 10 -> al(p, Material.IRON_INGOT, 4, new ItemStack(yun, 16));
                case 11 -> al(p, Material.IRON_INGOT, 24, new ItemStack(Material.END_STONE, 12));
                case 12 -> al(p, Material.IRON_INGOT, 10, new ItemStack(Material.STONE_SWORD));
                case 13 -> al(p, Material.GOLD_INGOT, 7, new ItemStack(Material.IRON_SWORD));
                case 14 -> al(p, Material.GOLD_INGOT, 3, new ItemStack(Material.GOLDEN_APPLE));
                case 15 -> al(p, Material.IRON_INGOT, 40, urun(Material.FIRE_CHARGE, 1, "§cAtes Topu", "§7Sag tikla!"));
                case 16 -> al(p, Material.EMERALD, 2, urun(Material.EGG, 1, "§bKopru Yumurtasi", "§7Firlat!"));
                case 22 -> al(p, Material.GOLD_INGOT, 4, new ItemStack(Material.TNT));
            }
        }
    }

    private void al(Player p, Material para, int fiyat, ItemStack urun) {
        if (p.getInventory().containsAtLeast(new ItemStack(para), fiyat)) {
            p.getInventory().removeItem(new ItemStack(para, fiyat));
            p.getInventory().addItem(urun);
            p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.5f);
        } else p.sendMessage("§cYetersiz kaynak!");
    }

    @EventHandler
    public void onVillager(PlayerInteractEntityEvent e) {
        if (e.getRightClicked() instanceof Villager v && v.getCustomName() != null && v.getCustomName().contains("MARKETI")) {
            e.setCancelled(true);
            marketAc(e.getPlayer());
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        Arena a = getOyuncuArenasi(e.getPlayer());
        if (a != null && a.oynaniyor) {
            a.koyulanBloklar.add(e.getBlock().getLocation());
            if (e.getBlock().getType() == Material.TNT) {
                e.getBlock().setType(Material.AIR);
                e.getBlock().getWorld().spawn(e.getBlock().getLocation().add(0.5, 0, 0.5), TNTPrimed.class);
            }
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        Arena a = getOyuncuArenasi(p);
        if (a == null) return;
        if (!a.oynaniyor) { e.setCancelled(true); return; }
        Block b = e.getBlock();
        if (b.getBlockData() instanceof Bed) {
            e.setCancelled(true);
            Takim ot = a.getOyuncuTakimi(p);
            for (Takim t : a.takimlar.values()) {
                if (t.yatak != null && t.yatak.distance(b.getLocation()) <= 2.5) {
                    if (t == ot) { p.sendMessage("§cKendi yatagini kiramazsin!"); return; }
                    if (!t.yatakVar) return;
                    t.yatakVar = false;
                    b.setType(Material.AIR);
                    a.mesajGonder("§f§lYATAK KIRILDI! " + t.renk + t.isim + " §7yatagi kirildi!");
                    a.sesCal(Sound.ENTITY_ENDER_DRAGON_GROWL);
                    return;
                }
            }
        } else if (!a.koyulanBloklar.contains(b.getLocation())) e.setCancelled(true);
    }
    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        Player olen = e.getEntity();
        Arena a = getOyuncuArenasi(olen);
        if (a == null || !a.oynaniyor) return;
        e.setDeathMessage(null);
        e.getDrops().clear();
        Player katil = olen.getKiller();
        Takim t = a.getOyuncuTakimi(olen);
        Bukkit.getScheduler().runTaskLater(this, () -> olen.spigot().respawn(), 1L);

        if (t != null && t.yatakVar) {
            a.mesajGonder(t.renk + olen.getName() + " §7oldu!");
            olen.setGameMode(GameMode.SPECTATOR);
            new BukkitRunnable() {
                int s = 5;
                @Override
                public void run() {
                    if (!a.oynaniyor || !a.oyuncular.contains(olen.getUniqueId())) { cancel(); return; }
                    if (s <= 0) {
                        olen.setGameMode(GameMode.SURVIVAL);
                        olen.teleport(t.dogus);
                        a.esyaVer(olen, t);
                        cancel();
                        return;
                    }
                    olen.sendTitle("§cOLDUN!", "§e" + s + " saniye...", 0, 25, 0);
                    s--;
                }
            }.runTaskTimer(this, 2L, 20L);
        } else {
            a.mesajGonder((t != null ? t.renk : "§7") + olen.getName() + " §b§lFINAL KILL!");
            if (katil != null) efektOynat(katil, olen.getLocation());
            if (t != null) t.oyuncular.remove(olen.getUniqueId());
            olen.setGameMode(GameMode.SPECTATOR);
            a.kazananKontrol();
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getItem() != null && e.getItem().getType() == Material.FIRE_CHARGE && e.getAction().name().contains("RIGHT")) {
            e.setCancelled(true);
            e.getItem().setAmount(e.getItem().getAmount() - 1);
            Fireball fb = e.getPlayer().launchProjectile(Fireball.class);
            fb.setVelocity(e.getPlayer().getLocation().getDirection().multiply(1.5));
        }
    }

    @EventHandler
    public void onEgg(PlayerEggThrowEvent e) {
        Arena a = getOyuncuArenasi(e.getPlayer());
        if (a == null || !a.oynaniyor) return;
        e.setHatching(false);
        Takim t = a.getOyuncuTakimi(e.getPlayer());
        Material yun = (t != null) ? t.yun : Material.WHITE_WOOL;
        Location loc = e.getEgg().getLocation();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                Block b = loc.clone().add(x, -1, z).getBlock();
                if (b.getType() == Material.AIR) { b.setType(yun); a.koyulanBloklar.add(b.getLocation()); }
            }
        }
    }

    private void efektOynat(Player k, Location loc) {
        String ef = seciliEfekt.getOrDefault(k.getUniqueId(), "simsek");
        if (ef.equals("simsek")) loc.getWorld().strikeLightningEffect(loc);
        else if (ef.equals("kan")) loc.getWorld().spawnParticle(Particle.CRIMSON_SPORE, loc.add(0, 1, 0), 80, 0.5, 0.5, 0.5, 0.1);
        else if (ef.equals("totem")) loc.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc.add(0, 1, 0), 80, 0.5, 0.5, 0.5, 0.3);
    }

    private void jeneratorDongusu() {
        new BukkitRunnable() {
            int t = 0;
            @Override
            public void run() {
                t++;
                for (Arena a : arenalar.values()) {
                    if (!a.oynaniyor) continue;
                    for (Jenerator j : a.jeneratorler) {
                        if (j.tip.equals("demir") && t % 2 == 0) j.konum.getWorld().dropItem(j.konum, new ItemStack(Material.IRON_INGOT));
                        if (j.tip.equals("altin") && t % 6 == 0) j.konum.getWorld().dropItem(j.konum, new ItemStack(Material.GOLD_INGOT));
                        if (j.tip.equals("elmas") && t % 25 == 0) j.konum.getWorld().dropItem(j.konum, new ItemStack(Material.DIAMOND));
                        if (j.tip.equals("zumrut") && t % 45 == 0) j.konum.getWorld().dropItem(j.konum, new ItemStack(Material.EMERALD));
                    }
                }
            }
        }.runTaskTimer(this, 20L, 20L);
    }

    public Arena getOyuncuArenasi(Player p) {
        for (Arena a : arenalar.values()) if (a.oyuncular.contains(p.getUniqueId())) return a;
        return null;
    }

    private void arenalariKaydet() {
        FileConfiguration c = getConfig();
        c.set("arenalar", null);
        for (Arena a : arenalar.values()) {
            String p = "arenalar." + a.ad;
            c.set(p + ".lobi", a.beklemeLobisi);
            for (var e : a.takimlar.entrySet()) {
                c.set(p + ".takimlar." + e.getKey() + ".dogus", e.getValue().dogus);
                c.set(p + ".takimlar." + e.getKey() + ".yatak", e.getValue().yatak);
            }
            for (int i = 0; i < a.jeneratorler.size(); i++) {
                c.set(p + ".jeneratorler." + i + ".tip", a.jeneratorler.get(i).tip);
                c.set(p + ".jeneratorler." + i + ".konum", a.jeneratorler.get(i).konum);
            }
        }
        saveConfig();
    }

    private void arenalariYukle() {
        FileConfiguration c = getConfig();
        if (!c.contains("arenalar")) return;
        for (String ad : c.getConfigurationSection("arenalar").getKeys(false)) {
            Arena a = new Arena(ad);
            String p = "arenalar." + ad;
            a.beklemeLobisi = c.getLocation(p + ".lobi");
            if (c.contains(p + ".takimlar")) {
                for (String tk : c.getConfigurationSection(p + ".takimlar").getKeys(false)) {
                    Takim t = a.takimlar.get(tk);
                    if (t != null) { t.dogus = c.getLocation(p + ".takimlar." + tk + ".dogus"); t.yatak = c.getLocation(p + ".takimlar." + tk + ".yatak"); }
                }
            }
            if (c.contains(p + ".jeneratorler")) {
                for (String jk : c.getConfigurationSection(p + ".jeneratorler").getKeys(false)) {
                    a.jeneratorler.add(new Jenerator(c.getString(p + ".jeneratorler." + jk + ".tip"), c.getLocation(p + ".jeneratorler." + jk + ".konum")));
                }
            }
            arenalar.put(ad.toLowerCase(), a);
        }
    }
    class Arena {
        String ad; Location beklemeLobisi; boolean oynaniyor = false;
        List<UUID> oyuncular = new ArrayList<>(); Map<String, Takim> takimlar = new LinkedHashMap<>();
        List<Jenerator> jeneratorler = new ArrayList<>(); Set<Location> koyulanBloklar = new HashSet<>();

        Arena(String ad) {
            this.ad = ad;
            takimlar.put("kirmizi", new Takim("Kirmizi", ChatColor.RED, Material.RED_WOOL, Color.RED));
            takimlar.put("mavi", new Takim("Mavi", ChatColor.BLUE, Material.BLUE_WOOL, Color.BLUE));
            takimlar.put("yesil", new Takim("Yesil", ChatColor.GREEN, Material.GREEN_WOOL, Color.GREEN));
            takimlar.put("sari", new Takim("Sari", ChatColor.YELLOW, Material.YELLOW_WOOL, Color.YELLOW));
        }

        void oyuncuKatil(Player p) {
            if (oynaniyor || beklemeLobisi == null) { p.sendMessage("§cArena uygun degil!"); return; }
            oyuncular.add(p.getUniqueId());
            p.teleport(beklemeLobisi);
            p.setGameMode(GameMode.ADVENTURE);
            p.getInventory().clear();
            mesajGonder("§e" + p.getName() + " §akatildi! (" + oyuncular.size() + "/8)");
            if (oyuncular.size() >= 2) oyunuBaslat();
        }

        void oyuncuAyril(Player p) {
            oyuncular.remove(p.getUniqueId());
            for (Takim t : takimlar.values()) t.oyuncular.remove(p.getUniqueId());
            p.getInventory().clear();
            p.setGameMode(GameMode.SURVIVAL);
            if (oynaniyor) kazananKontrol();
        }

        void oyunuBaslat() {
            oynaniyor = true;
            List<Takim> hazir = new ArrayList<>();
            for (Takim t : takimlar.values()) if (t.dogus != null) hazir.add(t);
            if (hazir.isEmpty()) return;
            int i = 0;
            for (UUID u : oyuncular) {
                Player p = Bukkit.getPlayer(u);
                if (p == null) continue;
                Takim t = hazir.get(i % hazir.size());
                t.oyuncular.add(u);
                t.yatakVar = true;
                p.teleport(t.dogus);
                p.setGameMode(GameMode.SURVIVAL);
                esyaVer(p, t);
                p.sendTitle("§a§lBASLADI!", "§eTakimin: " + t.renk + t.isim, 10, 40, 10);
                i++;
            }
        }

        void esyaVer(Player p, Takim t) {
            p.getInventory().clear();
            p.getInventory().addItem(new ItemStack(Material.WOODEN_SWORD));
            p.getInventory().setHelmet(zirh(Material.LEATHER_HELMET, t.deriRenk));
            p.getInventory().setChestplate(zirh(Material.LEATHER_CHESTPLATE, t.deriRenk));
            p.getInventory().setLeggings(zirh(Material.LEATHER_LEGGINGS, t.deriRenk));
            p.getInventory().setBoots(zirh(Material.LEATHER_BOOTS, t.deriRenk));
        }

        ItemStack zirh(Material mat, Color c) {
            ItemStack i = new ItemStack(mat);
            LeatherArmorMeta m = (LeatherArmorMeta) i.getItemMeta();
            m.setColor(c);
            i.setItemMeta(m);
            return i;
        }

        void kazananKontrol() {
            List<Takim> kalan = new ArrayList<>();
            for (Takim t : takimlar.values()) if (!t.oyuncular.isEmpty()) kalan.add(t);
            if (kalan.size() <= 1) {
                if (kalan.size() == 1) mesajGonder("§6§lKAZANAN: " + kalan.get(0).renk + kalan.get(0).isim);
                oynaniyor = false;
                haritayiSifirla();
                for (UUID u : new ArrayList<>(oyuncular)) {
                    Player p = Bukkit.getPlayer(u);
                    if (p != null) { p.getInventory().clear(); p.setGameMode(GameMode.SURVIVAL); }
                }
                oyuncular.clear();
                for (Takim t : takimlar.values()) { t.oyuncular.clear(); t.yatakVar = true; }
            }
        }

        void haritayiSifirla() {
            for (Location loc : koyulanBloklar) loc.getBlock().setType(Material.AIR);
            koyulanBloklar.clear();
        }

        Takim getOyuncuTakimi(Player p) {
            for (Takim t : takimlar.values()) if (t.oyuncular.contains(p.getUniqueId())) return t;
            return null;
        }

        void mesajGonder(String m) {
            for (UUID u : oyuncular) { Player p = Bukkit.getPlayer(u); if (p != null) p.sendMessage("§8[§cBedWars§8] " + m); }
        }

        void sesCal(Sound s) {
            for (UUID u : oyuncular) { Player p = Bukkit.getPlayer(u); if (p != null) p.playSound(p.getLocation(), s, 1f, 1f); }
        }
    }

    static class Takim {
        String isim; ChatColor renk; Material yun; Color deriRenk; Location dogus, yatak; boolean yatakVar = true; List<UUID> oyuncular = new ArrayList<>();
        Takim(String isim, ChatColor renk, Material yun, Color deriRenk) { this.isim = isim; this.renk = renk; this.yun = yun; this.deriRenk = deriRenk; }
    }

    static class Jenerator {
        String tip; Location konum;
        Jenerator(String tip, Location konum) { this.tip = tip; this.konum = konum; }
    }
}

