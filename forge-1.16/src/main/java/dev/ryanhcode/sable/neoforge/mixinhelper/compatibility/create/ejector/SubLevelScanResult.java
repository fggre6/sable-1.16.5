package dev.ryanhcode.sable.neoforge.mixinhelper.compatibility.create.ejector;

import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.util.math.BlockRayTraceResult;

public class SubLevelScanResult {
    private final BlockRayTraceResult result;
    private final ServerSubLevel serverSubLevel;

    public SubLevelScanResult(BlockRayTraceResult result, ServerSubLevel serverSubLevel) {
        this.result = result;
        this.serverSubLevel = serverSubLevel;
    }

    public BlockRayTraceResult result() { return this.result; }

    public ServerSubLevel serverSubLevel() { return this.serverSubLevel; }

}