package qouteall.imm_ptl.core.compat.mixin.sodium;

import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import net.caffeinemc.mods.sodium.client.render.chunk.translucent_sorting.trigger.CameraMovement;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.compat.iris_compatibility.IrisInterface;
import qouteall.imm_ptl.core.compat.sodium_compatibility.IESodiumRenderSectionManager;
import qouteall.imm_ptl.core.compat.sodium_compatibility.IESodiumWorldRenderer;
import qouteall.imm_ptl.core.compat.sodium_compatibility.SodiumPortalViews;

@Mixin(value = SodiumWorldRenderer.class, remap = false)
public abstract class MixinSodiumWorldRenderer implements IESodiumWorldRenderer {
    @Shadow
    @Final
    private Minecraft client;

    @Shadow
    private int renderDistance;

    @Shadow
    private Vector3d lastCameraPos;

    @Shadow
    private FogParameters lastFogParameters;

    @Shadow
    private boolean useTranslucencySorting;

    @Shadow
    private RenderSectionManager renderSectionManager;

    @Shadow
    private UniformBufferManager uniformBufferManager;

    @Shadow
    private void processChunkEvents() {}
    
    // the camera of the view that set up the terrain last
    @Unique
    private Vec3 ip_viewCameraPos = Vec3.ZERO;

    /**
     * A portal view replaces the terrain setup, see {@link IESodiumRenderSectionManager#ip_setupPortalView}.
     * The camera state that Sodium compares between frames (and the async culling) stays with the main view.
     */
    @Inject(method = "setupTerrain", at = @At("HEAD"), cancellable = true)
    private void ip_onSetupTerrain(
        Camera camera, Viewport viewport, FogParameters fogParameters, boolean useOcclusionCulling,
        boolean updateChunksImmediately, Matrix4f cullMatrix, CallbackInfo ci
    ) {
        ip_viewCameraPos = camera.position();
        SodiumPortalViews.View view = SodiumPortalViews.getCurrentView();
        if (view == null || view.renderer() != (Object) this) {
            return;
        }
        ci.cancel();

        if (!view.shared()) {
            // the rest of Sodium's setupTerrain, no outer view does it for this renderer
            processChunkEvents();
            if (client.options.getEffectiveRenderDistance() != renderDistance) {
                ((SodiumWorldRenderer) (Object) this).reload();
            }
            Vector3d pos = new Vector3d(ip_viewCameraPos.x, ip_viewCameraPos.y, ip_viewCameraPos.z);
            renderSectionManager.prepareFrame(pos);
            if (lastCameraPos != null && !pos.equals(lastCameraPos)) {
                renderSectionManager.processGFNIMovement(new CameraMovement(lastCameraPos, pos));
            }
            lastCameraPos = pos;
        }

        lastFogParameters = fogParameters;
        uniformBufferManager.prepareFrame();
        ((IESodiumRenderSectionManager) renderSectionManager).ip_setupPortalView(
            // the shadow casters of an Iris shadow pass need not be visible through the portal
            IrisInterface.invoker.isRenderingShadowMap() ? viewport : SodiumPortalViews.withPortalCulling(viewport),
            fogParameters, view.shared(),
            updateChunksImmediately, uniformBufferManager
        );
    }

    @Override
    public @Nullable OuterState ip_enterPortalView(boolean shared) {
        if (renderSectionManager == null) {
            return null;
        }
        // the regions keep the draw batches of the view that drew them last
        clearCachedBatches();
        if (!shared) {
            return null;
        }
        return new OuterState(
            ((IESodiumRenderSectionManager) renderSectionManager).ip_getViewState(), lastFogParameters, ip_viewCameraPos
        );
    }

    @Override
    public void ip_exitPortalView(@Nullable OuterState outerState) {
        if (outerState == null || renderSectionManager == null) {
            return;
        }
        ((IESodiumRenderSectionManager) renderSectionManager).ip_setViewState(outerState.view());
        lastFogParameters = outerState.fogParameters();
        ip_viewCameraPos = outerState.cameraPos();
        clearCachedBatches();
        // the outer view writes its terrain uniforms again
        uniformBufferManager.prepareFrame();
        //? if >=26.3 {
        // and prepares its draw batches again (before 26.3 they are filled while drawing)
        renderSectionManager.getChunkRenderer().prepare(
            renderSectionManager.getRenderLists(),
            new net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform(
                ip_viewCameraPos.x, ip_viewCameraPos.y, ip_viewCameraPos.z
            ),
            useTranslucencySorting
        );
        //?}
    }

    @Unique
    private void clearCachedBatches() {
        for (RenderRegion region : renderSectionManager.regions.getLoadedRegions()) {
            region.clearAllCachedBatches();
        }
    }
}
