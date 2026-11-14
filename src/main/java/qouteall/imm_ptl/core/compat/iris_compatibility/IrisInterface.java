package qouteall.imm_ptl.core.compat.iris_compatibility;

import net.irisshaders.iris.Iris;
import net.irisshaders.iris.api.v0.IrisApi;
import net.minecraft.client.renderer.LevelRenderer;
import org.jetbrains.annotations.Nullable;
import qouteall.q_misc_util.Helper;

import java.lang.reflect.Field;


public class IrisInterface {

    public static class Invoker {
        public boolean isIrisPresent() {
            return false;
        }

        public boolean isShaders() {
            return false;
        }

        public boolean isRenderingShadowMap() {
            return false;
        }

        public Object getPipeline(LevelRenderer worldRenderer) {
            return null;
        }

        public void setPipeline(LevelRenderer worldRenderer, Object pipeline) {

        }

        @Nullable
        public String getShaderpackName() {
            return null;
        }
    }

    /**
     * Iris 1.11 prepares its pipeline at the head of LevelRenderer.render and sets it to null at the end,
     * so a portal view of the level renderer that is still rendering (same dimension, mirrors) would leave
     * the outer render without a pipeline. MyGameRenderer puts the outer pipeline back after each portal view.
     * Without a shaderpack every pipeline is Iris's no-op vanilla pipeline, so a portal view inside the level render
     * is harmless. With a shaderpack the portal views are rendered after the level render, see {@link IrisPortalRenderer}.
     */
    public static class OnIrisPresent extends Invoker {

        // added by Iris's MixinLevelRenderer
        private final Field worldRendererPipelineField = Helper.noError(() -> {
            Field field = LevelRenderer.class.getDeclaredField("pipeline");
            field.setAccessible(true);
            return field;
        });

        @Override
        public boolean isIrisPresent() {
            return true;
        }

        // a loaded shaderpack, even for a dimension whose pipeline fell back to vanilla
        @Override
        public boolean isShaders() {
            return Iris.getCurrentPack().isPresent();
        }

        @Override
        public boolean isRenderingShadowMap() {
            return IrisApi.getInstance().isRenderingShadowPass();
        }

        @Override
        public Object getPipeline(LevelRenderer worldRenderer) {
            return Helper.noError(() -> worldRendererPipelineField.get(worldRenderer));
        }

        @Override
        public void setPipeline(LevelRenderer worldRenderer, Object pipeline) {
            Helper.noError(() -> {
                worldRendererPipelineField.set(worldRenderer, pipeline);
                return null;
            });
            // Iris's current pipeline is the one of the dimension rendered last (a portal view's),
            // make it the one of the current level again (creates it when missing, like the level render does)
            Iris.getPipelineManager().preparePipeline(Iris.getCurrentDimension());
        }

        @Nullable
        @Override
        public String getShaderpackName() {
            return Iris.getCurrentPack().isPresent() ? Iris.getCurrentPackName() : null;
        }
    }

    public static Invoker invoker = new Invoker();
}
