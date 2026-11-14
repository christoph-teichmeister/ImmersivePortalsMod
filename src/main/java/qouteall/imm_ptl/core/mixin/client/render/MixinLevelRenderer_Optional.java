package qouteall.imm_ptl.core.mixin.client.render;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.context_management.RenderStates;
import qouteall.imm_ptl.core.render.context_management.WorldRenderInfo;

/**
 * 26.x: the 1.21.1 hooks of this mixin (translucent sort in renderSectionLayer, camera position in setupRender,
 * clipping uniform update, view area position) target removed methods. What is left is avoiding the translucent
 * resort with the portal camera (the camera position of the section dispatcher is handled in MixinLevelRenderer).
 */
// avoid crashing with sodium
@Mixin(value = LevelRenderer.class, priority = 1100)
public class MixinLevelRenderer_Optional {
    //avoid translucent sort while rendering portal
    @Inject(
        method = "scheduleTranslucentSectionResort",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void onScheduleTranslucentResort(Vec3 cameraPos, CallbackInfo ci) {
        if (PortalRendering.isRendering()) {
            ci.cancel();
        }
    }

    //? if <26.2 {
    // the outer view of the same dimension (mirrors) still draws from the terrain buffers later in this frame
    // Optional because Sodium overwrites prepareChunkRenders (then there is nothing to wrap)
    @WrapWithCondition(
        method = "prepareChunkRenders",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher;uploadGlobalGeomBuffersToGPU()V"
        ),
        require = 0
    )
    private boolean shouldUploadTerrain(SectionRenderDispatcher instance) {
        Minecraft client = Minecraft.getInstance();
        return !(WorldRenderInfo.isRendering() && client.level != null &&
            client.level.dimension() == RenderStates.originalPlayerDimension);
    }
    //?}
}
