
package it.warpnest;

import java.io.*;
import java.util.*;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.player.*;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.plugin.java.JavaPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;

public final class Commands implements Listener, TabExecutor {
    private final JavaPlugin plugin;
    private final File file;
    private YamlConfiguration data;
    private int timeout;
    private record Request(UUID from, UUID to, boolean here, long until) {}
    private final List<Request> requests = new ArrayList<>();
    private final Map<UUID, Location> previous = new HashMap<>();
    private final Map<UUID, Long> cooldown = new HashMap<>();
    private final Set<UUID> moving = new HashSet<>();
    private static final Set<String> admin = Set.of("tutti", "riporta", "ricarica");
    public Commands(JavaPlugin owner) throws Exception {
        plugin = owner;
        file = new File(owner.getDataFolder(), "luoghi.yml");
        owner.saveDefaultConfig();
        read();
        for (String key : owner.getDescription().getCommands().keySet()) {
            PluginCommand c = Objects.requireNonNull(owner.getCommand(key));
            c.setExecutor(this);
            c.setTabCompleter(this);
        }
        Bukkit.getPluginManager().registerEvents(this, owner);
        Bukkit.getScheduler().runTaskTimer(owner, (Runnable)this::expire, 20L, 20L);
    }
    private void read() throws Exception {
        YamlConfiguration next = new YamlConfiguration();
        if (file.exists()) next.load(file);
        YamlConfiguration settings = new YamlConfiguration();
        settings.load(new File(plugin.getDataFolder(), "config.yml"));
        timeout = Math.clamp(settings.getInt("timeout-seconds", 60), 5, 600);
        data = next;
    }
    private boolean message(CommandSender s, String text) {
        if (s != null) s.sendMessage("[WarpNest] " + text);
        return true;
    }
    private UUID id(Player p) { return p.getUniqueId(); }
    private String pref(UUID a, String key) { return "prefs." + a + "." + key; }
    private boolean flag(UUID a, String key) { return data.getBoolean(pref(a,key)); }
    private boolean blocked(UUID a, UUID b) {
        return flag(a,"block."+b) || flag(b,"block."+a);
    }
    private boolean allowed(UUID a, UUID b, boolean here) {
        return !blocked(a,b) && !flag(b,"ignore."+a) && !flag(here ? a : b,"off");
    }
    private void expire() {
        long now = System.currentTimeMillis();
        requests.removeIf(r -> r.until <= now);
    }
    private boolean toggle(Player p, String key, String label) {
        String path = pref(id(p),key);
        boolean value = !data.getBoolean(path);
        data.set(path,value);
        try { data.save(file); }
        catch(IOException e) { data.set(path,!value); return message(p,"Scrittura non riuscita."); }
        requests.removeIf(r -> !allowed(r.from,r.to,r.here));
        return message(p,label + (value ? ": attivo" : ": disattivato"));
    }
    private void teleport(Player p, Location loc) {
        UUID key = id(p);
        if (!moving.add(key)) { message(p,"Teletrasporto già in corso."); return; }
        try {
            p.teleportAsync(loc).whenComplete((ok,err) -> {
                moving.remove(key);
                if (p.isOnline()) message(p, Boolean.TRUE.equals(ok) ? "Teletrasporto completato." : "Teletrasporto non riuscito.");
            });
        } catch(RuntimeException e) { moving.remove(key); message(p,"Destinazione non disponibile."); }
    }
    @EventHandler(priority=EventPriority.MONITOR, ignoreCancelled=true)
    public void moved(PlayerTeleportEvent e) {
        if (e.getTo() != null && !e.getFrom().equals(e.getTo())) previous.put(id(e.getPlayer()),e.getFrom().clone());
    }
    /** Salva l'ultimo punto di morte separatamente dai luoghi personali. */
    @EventHandler(priority=EventPriority.MONITOR)
    public void died(PlayerDeathEvent event) {
        Player p = event.getPlayer();
        Location loc = p.getLocation();
        String key = "deaths." + id(p);
        data.set(key + ".world", p.getWorld().getUID().toString());
        data.set(key + ".x", loc.getX());
        data.set(key + ".y", loc.getY());
        data.set(key + ".z", loc.getZ());
        data.set(key + ".yaw", loc.getYaw());
        data.set(key + ".pitch", loc.getPitch());
        try { data.save(file); }
        catch (IOException e) {
            plugin.getLogger().warning("Impossibile salvare il punto di morte di " + p.getName() + ": " + e);
            message(p, "Impossibile salvare su disco il punto di morte; avvisa un amministratore.");
        }
    }

    private boolean death(Player p) {
        var saved = data.getConfigurationSection("deaths." + id(p));
        Location target;
        if (saved == null) {
            // Paper può già conoscere l'ultimo punto anche prima dell'installazione del plugin.
            target = p.getLastDeathLocation();
            if (target == null) return message(p, "Nessun punto di morte disponibile.");
        } else {
            World world;
            try { world = Bukkit.getWorld(UUID.fromString(saved.getString("world", ""))); }
            catch (IllegalArgumentException ex) { return message(p, "Identificativo del mondo del punto di morte non valido."); }
            if (world == null) return message(p, "Il mondo del punto di morte non è caricato.");
            target = new Location(world, saved.getDouble("x"), saved.getDouble("y"), saved.getDouble("z"),
                    (float) saved.getDouble("yaw"), (float) saved.getDouble("pitch"));
        }
        if (!target.isWorldLoaded()) return message(p, "Il mondo del punto di morte non è caricato.");
        teleport(p, target.clone());
        return true;
    }
    @EventHandler public void quit(PlayerQuitEvent e) {
        UUID u = id(e.getPlayer());
        requests.removeIf(r -> r.from.equals(u) || r.to.equals(u));
        cooldown.remove(u); previous.remove(u); moving.remove(u);
    }
    private boolean back(Player p) {
        Location l = previous.get(id(p));
        if (l == null || !l.isWorldLoaded()) return message(p,"Nessuna posizione precedente disponibile.");
        teleport(p,l.clone()); return true;
    }
    private Component button(String title, String cmd) {
        return Component.text(" ["+title+"] ",NamedTextColor.GREEN).clickEvent(ClickEvent.runCommand("/warpnest:"+cmd));
    }
    private void menu(Player p) {
        message(p,"Menu • seleziona un’azione");
        p.sendMessage(button("Luoghi","luoghi").append(button("Indietro","torna")).append(button("Info","info")));
        p.sendMessage(button(flag(id(p),"off") ? "Abilita arrivi" : "Disabilita arrivi","accesso")
            .append(button(flag(id(p),"auto") ? "Disattiva auto" : "Attiva auto","auto")));
        for (Request r : requests) if (r.to.equals(id(p))) {
            Player q = Bukkit.getPlayer(r.from);
            if (q != null) prompt(p,q,r.here);
        }
    }
    private void prompt(Player p, Player q, boolean here) {
        String name = q.getName();
        message(p,name+(here ? " ti invita a raggiungerlo." : " vuole raggiungerti."));
        p.sendMessage(button("Accetta","si "+name).append(button("Rifiuta","no "+name)));
    }
    private boolean send(Player a,Player b,boolean here) {
        UUID u=id(a), v=id(b);
        if (u.equals(v) || !a.canSee(b) || !b.canSee(a) || !allowed(u,v,here)) return false;
        if (requests.stream().anyMatch(r -> r.from.equals(u) && r.to.equals(v))) return false;
        if (!here && flag(v,"auto")) {
            message(b,"Accettazione automatica: "+a.getName());
            teleport(a,b.getLocation());
        } else {
            requests.add(new Request(u,v,here,System.currentTimeMillis()+timeout*1000L));
            prompt(b,a,here);
            message(b,"Scadenza: "+timeout+" secondi.");
        }
        return true;
    }
    private boolean answer(Player p,String cmd,String[] args) {
        boolean cancel = cmd.equals("annulla");
        if (args.length>1 || (cancel && args.length!=1)) return false;
        List<Request> found = requests.stream().filter(r -> (cancel?r.from:r.to).equals(id(p))).filter(r -> {
            Player other=Bukkit.getPlayer(cancel?r.to:r.from);
            return other!=null && (args.length==0 || other.getName().equalsIgnoreCase(args[0]));
        }).toList();
        if (found.isEmpty()) return message(p,"Nessuna richiesta valida.");
        if (found.size()>1) return message(p,"Più richieste: specifica il giocatore o usa /menu.");
        Request r=found.get(0); requests.remove(r);
        Player q=Bukkit.getPlayer(cancel?r.to:r.from);
        if (q==null) return message(p,"Giocatore offline.");
        if (cancel || cmd.equals("no")) {
            message(q,p.getName()+(cancel ? " ha annullato la richiesta." : " ha rifiutato la richiesta."));
            return message(p,cancel ? "Richiesta annullata." : "Richiesta rifiutata.");
        }
        if (!allowed(r.from,r.to,r.here) || !q.canSee(p) || !p.canSee(q)) return message(p,"Richiesta non disponibile.");
        message(q,p.getName()+" ha accettato.");
        teleport(r.here?p:q,(r.here?q:p).getLocation());
        return message(p,"Richiesta accettata.");
    }
    @Override public boolean onCommand(CommandSender sender, Command c, String label,String[] args) {
        String cmd=c.getName();
        if (admin.contains(cmd) && !sender.hasPermission("warpnest.admin")) return message(sender,"Permesso negato.");
        expire();
        if (cmd.equals("ricarica")) {
            if (args.length!=0) return false;
            try { read(); requests.clear(); return message(sender,"Configurazione e luoghi ricaricati. Richieste azzerate."); }
            catch(Exception e) { return message(sender,"Errore YAML: "+e.getMessage()); }
        }
        if (cmd.equals("info")) return message(sender,"WarpNest 1.2.0 | "+Bukkit.getName()+" "+Bukkit.getVersion()+" | Java "+Runtime.version().feature()+" | Scadenza: "+timeout+" s");
        if (cmd.equals("riporta")) {
            if (args.length!=1) return false;
            Player q=Bukkit.getPlayerExact(args[0]);
            if (q==null) return message(sender,"Giocatore offline.");
            message(sender,"Ritorno richiesto per "+q.getName()); return back(q);
        }
        if (!(sender instanceof Player p)) return message(sender,"Comando riservato ai giocatori.");
        if (Set.of("salva","vai","luoghi","elimina").contains(cmd)) return places(sender,c,label,args);
        if (cmd.equals("morte")) {
            if (args.length != 0) return false;
            return death(p);
        }
        if (Set.of("si","no","annulla").contains(cmd)) return answer(p,cmd,args);
        if (Set.of("menu","torna","accesso","auto","tutti").contains(cmd) && args.length!=0) return false;
        switch(cmd) {
            case "menu": menu(p); return true;
            case "torna": return back(p);
            case "accesso": return toggle(p,"off","Blocco degli arrivi");
            case "auto": return toggle(p,"auto","Accettazione automatica di /vado");
        }
        Player q = null;
        if (!cmd.equals("tutti")) {
            if (args.length!=1) return false;
            q=Bukkit.getPlayerExact(args[0]);
            if (q==null || !p.canSee(q) || id(p).equals(id(q))) return message(p,"Seleziona un altro giocatore online.");
            if (cmd.equals("ignora")) return toggle(p,"ignore."+id(q),"Ignora "+q.getName());
            if (cmd.equals("blocca")) return toggle(p,"block."+id(q),"Blocco con "+q.getName());
        }
        long now=System.currentTimeMillis();
        if (cooldown.getOrDefault(id(p),0L)>now) return message(p,"Attendi prima di inviare altre richieste.");
        cooldown.put(id(p),now+(q==null?30000:3000));
        if (q==null) {
            int count=0;
            for(Player online:Bukkit.getOnlinePlayers()) if(send(p,online,true)) count++;
            return message(p,"Inviti inviati: "+count);
        }
        return message(p,send(p,q,cmd.equals("vieni")) ? "Richiesta inviata a "+q.getName() : "Richiesta già presente o non disponibile.");
    }
    @Override public List<String> onTabComplete(CommandSender sender, Command c,String label,String[] args) {
        if (args.length!=1) return List.of();
        if (Set.of("vai","elimina").contains(c.getName())) return placeTabs(sender,c,label,args);
        if (!Set.of("vado","vieni","ignora","blocca","si","no","annulla","riporta").contains(c.getName())) return List.of();
        return Bukkit.getOnlinePlayers().stream().filter(q -> !(sender instanceof Player p) || (p!=q && p.canSee(q))).map(Player::getName).filter(s -> s.regionMatches(true,0,args[0],0,args[0].length())).sorted().toList();
    }
    private List<String> names(Player p) {
        var section = data.getConfigurationSection(p.getUniqueId().toString());
        return section == null ? List.of() : section.getKeys(false).stream().sorted().toList();
    }

    private boolean places(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) return message(sender,"Comando riservato ai giocatori.");
        String cmd = command.getName();
        if (cmd.equals("luoghi")) {
            if (args.length != 0) return false;
            var list = names(p);
            return message(p,list.isEmpty() ? "Nessun luogo salvato." : "I tuoi luoghi: " + String.join(", ", list));
        }
        if (args.length != 1) return false;
        if (!args[0].matches("[A-Za-z0-9_-]{1,32}")) return message(p,"Usa da 1 a 32 lettere, numeri, trattini o underscore.");
        String name = args[0].toLowerCase(Locale.ROOT);
        String key = p.getUniqueId() + "." + name;
        var old = data.getConfigurationSection(key);
        if (old == null && !cmd.equals("salva")) return message(p,"Luogo non trovato: " + name);
        if (cmd.equals("vai")) {
            World world;
            try { world = Bukkit.getWorld(UUID.fromString(old.getString("world", ""))); }
            catch (IllegalArgumentException ex) { return message(p,"Identificativo del mondo non valido."); }
            if (world == null) return message(p,"Il mondo non è caricato.");
            Location target = new Location(world, old.getDouble("x"), old.getDouble("y"), old.getDouble("z"),
                (float)old.getDouble("yaw"), (float)old.getDouble("pitch"));
            teleport(p, target);
            return true;
        }
        if (cmd.equals("salva")) {
            if (old != null) return message(p,"Nome già in uso. Per sostituirlo usa prima /elimina " + name);
            Location loc = p.getLocation();
            var entry = data.createSection(key);
            entry.set("world", p.getWorld().getUID().toString());
            entry.set("x",loc.getX()); entry.set("y",loc.getY()); entry.set("z",loc.getZ());
            entry.set("yaw",loc.getYaw()); entry.set("pitch",loc.getPitch());
        } else if (cmd.equals("elimina")) data.set(key,null);
        else return false;
        try { data.save(file); }
        catch (IOException e) {
            data.set(key,old);
            plugin.getLogger().severe(e.toString());
            return message(p,"Errore di scrittura. Modifica annullata.");
        }
        return message(p,(cmd.equals("salva") ? "Luogo salvato: " : "Luogo eliminato: ") + name);
    }
    private List<String> placeTabs(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player p && args.length == 1 && Set.of("vai","elimina").contains(cmd.getName()))
            return names(p).stream().filter(n -> n.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        return List.of();
    }
}
