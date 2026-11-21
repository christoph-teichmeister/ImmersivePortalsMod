package qouteall.imm_ptl.peripheral.mixin.common.alternate_dimension;

import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.3 {
import net.minecraft.core.Holder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import org.spongepowered.asm.mixin.gen.Invoker;
import java.util.Set;
//?}

/**
 * Since 26.3 noise filling, surface and carvers are private parts of
 * {@link NoiseBasedChunkGenerator#buildTerrain}. The alternate dimensions take the noise
 * from one generator and the surface and carvers from another, like up to 26.2.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public interface IENoiseBasedChunkGenerator_AlternateDim {
    //? if >=26.3 {
    @Invoker("createNoiseChunk")
    NoiseChunk ip_createNoiseChunk(
        ChunkAccess chunk, StructureManager structureManager, Blender blender,
        RandomState randomState, NoiseSettings noiseSettings
    );

    @Invoker("doFill")
    void ip_doFill(NoiseChunk noiseChunk, ChunkAccess chunk);

    @Invoker("buildSurface")
    void ip_buildSurface(
        ChunkAccess chunk, NoiseChunk noiseChunk, RandomState randomState,
        BiomeManager biomeManager, Set<Holder<Biome>> possibleBiomes, MaterialRule materialRule
    );

    @Invoker("generateCarvers")
    void ip_generateCarvers(
        ChunkAccess chunk, Blender blender, NoiseChunk noiseChunk, RandomState randomState,
        BiomeManager biomeManager, WorldGenRegion carverBiomeRegion, MaterialRule materialRule
    );
    //?}
}
