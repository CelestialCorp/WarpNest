package it.warpnest;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * WarpNest — salva i tuoi luoghi preferiti e teletrasportati con un comando.
 *
 * <p>Ogni giocatore può salvare posizioni con un nome (/salva), tornare in un
 * luogo salvato (/vai), vedere l'elenco dei propri luoghi (/luoghi) ed
 * eliminarli (/elimina). I dati sono personali (per UUID) e persistono in
 * {@code plugins/WarpNest/luoghi.yml} dopo il riavvio del server.</p>
 *
 * <p>Target: Paper 26.4 (Paper API 26.4.build.71-alpha), Java 25.</p>
 */
public final class WarpNest extends JavaPlugin {

    /** Dati persistenti: chiave = UUID giocatore, sottosezione = nome luogo. */
    private final YamlConfiguration data = new YamlConfiguration();
    private File file;

    @Override
    public void onEnable() {
        getDataFolder().mkdirs();
        file = new File(getDataFolder(), "luoghi.yml");
        try {
            if (file.exists()) {
                data.load(file);
            }
        } catch (Exception e) {
            getLogger().severe("Impossibile leggere i luoghi: " + e);
            getServer().getPluginManager().disablePlugin(this);
        }
        getLogger().info("WarpNest 1.0.0 attivo: /salva, /vai, /luoghi, /elimina.");
    }

    /** Nomi dei luoghi salvati da un giocatore, in ordine alfabetico. */
    private List<String> names(Player p) {
        var section = data.getConfigurationSection(p.getUniqueId().toString());
        return section == null ? List.of() : section.getKeys(false).stream().sorted().toList();
    }

    private boolean message(CommandSender s, String text) {
        s.sendMessage("[WarpNest] " + text);
        return true;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) {
            return message(sender, "Comando riservato ai giocatori.");
        }
        String cmd = command.getName();

        if (cmd.equals("luoghi")) {
            if (args.length != 0) {
                return false;
            }
            var list = names(p);
            return message(p, list.isEmpty() ? "Nessun luogo salvato." : "I tuoi luoghi: " + String.join(", ", list));
        }

        if (args.length != 1) {
            return false;
        }
        if (!args[0].matches("[A-Za-z0-9_-]{1,32}")) {
            return message(p, "Usa da 1 a 32 lettere, numeri, trattini o underscore.");
        }
        String name = args[0].toLowerCase(Locale.ROOT);
        String key = p.getUniqueId() + "." + name;
        var old = data.getConfigurationSection(key);
        if (old == null && !cmd.equals("salva")) {
            return message(p, "Luogo non trovato: " + name);
        }

        if (cmd.equals("vai")) {
            World world;
            try {
                world = Bukkit.getWorld(UUID.fromString(old.getString("world", "")));
            } catch (IllegalArgumentException ex) {
                return message(p, "Identificativo del mondo non valido.");
            }
            if (world == null) {
                return message(p, "Il mondo non è caricato.");
            }
            Location target = new Location(world, old.getDouble("x"), old.getDouble("y"), old.getDouble("z"),
                    (float) old.getDouble("yaw"), (float) old.getDouble("pitch"));
            p.teleportAsync(target).whenComplete((ok, err) -> {
                if (p.isOnline()) {
                    message(p, Boolean.TRUE.equals(ok) ? "Arrivo a: " + name : "Teletrasporto fallito.");
                }
            });
            return true;
        }

        if (cmd.equals("salva")) {
            if (old != null) {
                return message(p, "Nome già in uso. Per sostituirlo usa prima /elimina " + name);
            }
            Location loc = p.getLocation();
            var entry = data.createSection(key);
            entry.set("world", p.getWorld().getUID().toString());
            entry.set("x", loc.getX());
            entry.set("y", loc.getY());
            entry.set("z", loc.getZ());
            entry.set("yaw", loc.getYaw());
            entry.set("pitch", loc.getPitch());
        } else if (cmd.equals("elimina")) {
            data.set(key, null);
        } else {
            return false;
        }

        try {
            data.save(file);
        } catch (IOException e) {
            // Ripristina lo stato precedente se la scrittura su disco fallisce.
            data.set(key, old);
            getLogger().severe(e.toString());
            return message(p, "Errore di scrittura. Modifica annullata.");
        }
        return message(p, (cmd.equals("salva") ? "Luogo salvato: " : "Luogo eliminato: ") + name);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String label, String[] args) {
        if (sender instanceof Player p && args.length == 1 && Set.of("vai", "elimina").contains(cmd.getName())) {
            return names(p).stream()
                    .filter(n -> n.startsWith(args[0].toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return List.of();
    }
}
