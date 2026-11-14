package qouteall.imm_ptl.core.compat.sodium_compatibility;

import net.caffeinemc.mods.sodium.api.texture.SpriteUtil;
import net.caffeinemc.mods.sodium.client.render.chunk.map.ChunkStatus;
import net.caffeinemc.mods.sodium.client.render.chunk.map.ChunkTrackerHolder;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public class SodiumInterface {

    public static class Invoker {
        public boolean isSodiumPresent() {
            return false;
        }

        /**
         * Called before a portal view is extracted and rendered with the given level renderer.
         * @return the view to pass to {@link #exitPortalView}
         */
        @Nullable
        public Object enterPortalView(LevelRenderer levelRenderer, LevelRenderer outerLevelRenderer) {
            return null;
        }

        public void exitPortalView(@Nullable Object view) {

        }

        public void setPortalViewProjection(Matrix4f projection) {

        }

        public void markSpriteActive(TextureAtlasSprite sprite) {

        }

        public void onClientChunkLoaded(ClientLevel world, int chunkX, int chunkZ) {

        }

        public void onClientChunkUnloaded(ClientLevel world, int chunkX, int chunkZ) {

        }
    }

    public static Invoker invoker = new Invoker();

    // only loaded when Sodium is present
    public static class OnSodiumPresent extends Invoker {
        @Override
        public boolean isSodiumPresent() {
            return true;
        }

        @Override
        public Object enterPortalView(LevelRenderer levelRenderer, LevelRenderer outerLevelRenderer) {
            return SodiumPortalViews.enter(levelRenderer, outerLevelRenderer);
        }

        @Override
        public void exitPortalView(@Nullable Object view) {
            SodiumPortalViews.exit((SodiumPortalViews.View) view);
        }

        @Override
        public void setPortalViewProjection(Matrix4f projection) {
            SodiumPortalViews.setProjection(projection);
        }

        @Override
        public void markSpriteActive(TextureAtlasSprite sprite) {
            SpriteUtil.INSTANCE.markSpriteActive(sprite);
        }

        // IP's client chunk map replaces the vanilla methods that Sodium hooks
        @Override
        public void onClientChunkLoaded(ClientLevel world, int chunkX, int chunkZ) {
            ChunkTrackerHolder.get(world).onChunkStatusAdded(chunkX, chunkZ, ChunkStatus.FLAG_HAS_BLOCK_DATA);
        }

        @Override
        public void onClientChunkUnloaded(ClientLevel world, int chunkX, int chunkZ) {
            ChunkTrackerHolder.get(world).onChunkStatusRemoved(chunkX, chunkZ, ChunkStatus.FLAG_HAS_BLOCK_DATA);
        }
    }
}
