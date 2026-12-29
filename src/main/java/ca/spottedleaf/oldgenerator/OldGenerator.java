package ca.spottedleaf.oldgenerator;

import ca.spottedleaf.oldgenerator.generator.b173.Beta173ChunkGenerator;
import ca.spottedleaf.oldgenerator.generator.b173.listener.SkyGenerationListener;
import ca.spottedleaf.oldgenerator.listener.LegacyPopulateHack;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;

public final class OldGenerator extends JavaPlugin {

    @Override
    public void onLoad() {}

    protected void setupMetrics() {
        final Metrics metrics = new Metrics(this, 7761);
        // TODO custom charts?
    }

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(new LegacyPopulateHack(), this);
        Bukkit.getPluginManager().registerEvents(new SkyGenerationListener(this), this);
        this.setupMetrics();
    }

    @Override
    public void onDisable() {}

    @Override
    public ChunkGenerator getDefaultWorldGenerator(final String worldName, final String id) {
        if (id == null || (!id.equalsIgnoreCase("b173") && !id.equalsIgnoreCase("sb173")
                && !id.equalsIgnoreCase("alpha") && !id.equalsIgnoreCase("alpha_winter")
                && !id.equalsIgnoreCase("infdev"))) {
            this.getLogger().warning("Id '" + id + "' is invalid, accepted ids: "
                    + "b173, sb173, alpha, alpha_winter, infdev");
            return null;
        }
        // TODO configurable
        final boolean skylands = id.equalsIgnoreCase("sb173");
        final boolean alphaWinter = id.equalsIgnoreCase("alpha_winter");
        final boolean alpha = alphaWinter || id.equalsIgnoreCase("alpha");
        final boolean infdev = id.equalsIgnoreCase("infdev");
        this.getLogger().info("Registering world generator for world '" + worldName + "' with configuration: {skylands:"
                + skylands + ", alpha:" + alpha + ", alphaWinter:" + alphaWinter + ", infdev:" + infdev + "}");
        return new Beta173ChunkGenerator(skylands, alpha, infdev, alphaWinter);
    }
}
