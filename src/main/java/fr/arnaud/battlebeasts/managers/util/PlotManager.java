package fr.arnaud.battlebeasts.managers.util;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.function.operation.Operation;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.session.ClipboardHolder;
import fr.arnaud.battlebeasts.BattleBeasts;
import org.bukkit.World;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

public class PlotManager {

    private final BattleBeasts plugin;

    private final int plotSize;
    private final File schematicFile;
    private Clipboard clipboard;

    private final Set<Vector> occupiedPlots = ConcurrentHashMap.newKeySet();

    public PlotManager(int plotSize, String schematicName) {
        this.plugin = BattleBeasts.getInstance();
        this.plotSize = plotSize;
        this.schematicFile = new File(plugin.getDataFolder(), "schematics/" + schematicName + ".schem");
        loadSchematic();
    }

    public Vector claimNextAvailablePlot() {
        int x = 0;
        int z = 0;
        int n = 0;
        int dx = 0;
        int dz = -1;

        int attempts = 0;
        while (attempts++ < 10_000) {
            Vector currentPlot = new Vector(x * plotSize, 66, z * plotSize);
            if (!occupiedPlots.contains(currentPlot)) {
                occupiedPlots.add(currentPlot);
                return currentPlot;
            }

            if (x == n && z == -n) { dx = -1; dz = 0; }
            else if (x == -n && z == -n) { dx = 0; dz = 1; }
            else if (x == -n && z == n) { dx = 1; dz = 0; }
            else if (x == n && z == n) { dx = 0; dz = -1; n++; }

            x += dx;
            z += dz;
        }
        plugin.getLogger().severe("Failed to find available plot after 10,000 attempts!");
        return new Vector(0, 66, 0);
    }

    public void freePlot(Vector plotOrigin) {
        occupiedPlots.remove(plotOrigin);
    }

    public void loadSchematic() {
        if (!schematicFile.exists()) {
            plugin.getLogger().log(Level.SEVERE, "Schematic File not found at: " + schematicFile.getPath());
            return;
        }

        ClipboardFormat format = ClipboardFormats.findByFile(schematicFile);
        if (format == null) {
            plugin.getLogger().log(Level.SEVERE, "Unknown schematic format for: " + schematicFile.getName());
            return;
        }

        try (ClipboardReader reader = format.getReader(Files.newInputStream(schematicFile.toPath()))) {
            this.clipboard = reader.read();
            plugin.getLogger().info("Successfully loaded schematic.");
        } catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, "Could not load schematic.", e);
        }
    }

    public void pasteSchematic(World world, Vector plotOrigin) {
        if (clipboard == null) {
            plugin.getLogger().log(Level.SEVERE, "Schematic is not loaded!");
            return;
        }

        if (world == null) return;

        com.sk89q.worldedit.world.World weWorld = BukkitAdapter.adapt(world);

        try (EditSession editSession = WorldEdit.getInstance().getEditSessionFactory().getEditSession(weWorld, -1)) {
            Operation operation = new ClipboardHolder(clipboard)
                    .createPaste(editSession)
                    .to(BlockVector3.at(plotOrigin.getX(), 66, plotOrigin.getZ()))
                    .ignoreAirBlocks(true)
                    .build();
            Operations.complete(operation);
        } catch (WorldEditException e) {
            plugin.getLogger().log(Level.WARNING, "Could not paste schematic.", e);
        }
    }
}
