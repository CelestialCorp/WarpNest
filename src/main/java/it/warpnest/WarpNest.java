package it.warpnest;
import org.bukkit.plugin.java.JavaPlugin;
public final class WarpNest extends JavaPlugin {
    @Override public void onEnable() {
        try { new Commands(this); }
        catch (Exception e) { getLogger().severe("Avvio fallito: " + e); getServer().getPluginManager().disablePlugin(this); }
    }
}
