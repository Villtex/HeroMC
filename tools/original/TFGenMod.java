// A helper mod for the original Hexxit 1.5.2 server (tools/original_twilight.sh): the server makes chunks of the
// Twilight Forest (dimension 7) only around players. 100 server ticks after the start this loads dimension 7, has its
// ChunkProviderServer load (generate and populate) every chunk of a rectangle and saves them, so that
// tools/compare_original.py can compare the original's Twilight Forest with the port. Obfuscated names of 1.5.2:
// iz = WorldServer (field b = theChunkProviderServer), iy = ChunkProviderServer (c = loadChunk, a(boolean, lc) = saveChunks).
// Default package, because the obfuscated classes are in it. Rectangle from -Dtfgen.x0/.z0/.x1/.z1 (chunks).
import java.util.EnumSet;

import cpw.mods.fml.common.ITickHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.TickType;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.network.NetworkMod;
import cpw.mods.fml.common.registry.TickRegistry;
import cpw.mods.fml.relauncher.Side;
import net.minecraftforge.common.DimensionManager;

@Mod(modid = "TFGen", name = "TFGen", version = "1")
@NetworkMod(clientSideRequired = false, serverSideRequired = false)
public class TFGenMod implements ITickHandler {
    private int ticks;
    private boolean done;

    @Mod.Init
    public void init(FMLInitializationEvent event) {
        TickRegistry.registerTickHandler(this, Side.SERVER);
    }

    public void tickStart(EnumSet<TickType> type, Object... data) {
    }

    public void tickEnd(EnumSet<TickType> type, Object... data) {
        if (this.done || ++this.ticks < 100) {
            return;
        }
        this.done = true;
        int dim = Integer.getInteger("tfgen.dim", 7);
        int x0 = Integer.getInteger("tfgen.x0", -12), z0 = Integer.getInteger("tfgen.z0", -12);
        int x1 = Integer.getInteger("tfgen.x1", 12), z1 = Integer.getInteger("tfgen.z1", 12);
        if (DimensionManager.getWorld(dim) == null) {
            DimensionManager.initDimension(dim);
        }
        iz world = DimensionManager.getWorld(dim);
        iy provider = world.b;
        long start = System.currentTimeMillis();
        int n = 0;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                provider.c(x, z);
                n++;
            }
        }
        provider.a(true, null);
        System.out.println("TFGEN done: " + n + " chunks of dimension " + dim + " in " + (System.currentTimeMillis() - start) + " ms");
    }

    public EnumSet<TickType> ticks() {
        return EnumSet.of(TickType.SERVER);
    }

    public String getLabel() {
        return "TFGen";
    }
}
