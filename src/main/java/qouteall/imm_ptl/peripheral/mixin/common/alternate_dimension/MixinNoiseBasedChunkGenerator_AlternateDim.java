package qouteall.imm_ptl.peripheral.mixin.common.alternate_dimension;

import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import qouteall.imm_ptl.peripheral.alternate_dimension.NormalSkylandGenerator;
//?}

@Mixin(NoiseBasedChunkGenerator.class)
public class MixinNoiseBasedChunkGenerator_AlternateDim {
    //? if >=26.3 {
    /**
     * Up to 26.2 carvers only replaced solid blocks (the carver_replaceables tag).
     * Since 26.3 the carving mask also replaces air with what the aquifer returns,
     * so the overworld aquifer of the skyland would fill carved air below sea level with floating water.
     */
    @ModifyVariable(method = "applyCarvingMask", at = @At("HEAD"), argsOnly = true)
    private CarvingMask.Filter ip_skylandCarveOnlySolid(
        CarvingMask.Filter filter, @Local(argsOnly = true) ChunkAccess chunk
    ) {
        if (!((Object) this instanceof NormalSkylandGenerator)) {
            return filter;
        }
        ChunkPos chunkPos = chunk.getPos();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        return (x, y, z) -> (filter == null || filter.test(x, y, z))
            && !chunk.getBlockState(pos.set(chunkPos.getBlockX(x), y, chunkPos.getBlockZ(z))).isAir();
    }
    //?}
}
