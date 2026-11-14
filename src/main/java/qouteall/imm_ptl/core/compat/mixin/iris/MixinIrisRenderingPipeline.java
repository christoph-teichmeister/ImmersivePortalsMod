package qouteall.imm_ptl.core.compat.mixin.iris;

import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.render.MyRenderHelper;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;

/**
 * A mirror view is drawn with glCullFace(GL_FRONT) (MyGameRenderer). Iris's shadow pass and its full screen passes
 * (composites, final pass) must keep the normal cull face, or their quads are culled and the mirror view stays empty.
 */
@Mixin(value = IrisRenderingPipeline.class, remap = false)
public class MixinIrisRenderingPipeline {
    @Inject(
        method = {"beginLevelRendering", "renderShadows", "beginHand", "beginTranslucents", "finalizeLevelRendering"},
        at = @At("HEAD")
    )
    private void ip_onPassBegin(CallbackInfo ci) {
        if (PortalRendering.isRenderingOddNumberOfMirrors()) {
            MyRenderHelper.recoverFaceCulling();
        }
    }

    @Inject(
        method = {"beginLevelRendering", "renderShadows", "beginHand", "beginTranslucents", "finalizeLevelRendering"},
        at = @At("RETURN")
    )
    private void ip_onPassEnd(CallbackInfo ci) {
        if (PortalRendering.isRenderingOddNumberOfMirrors()) {
            MyRenderHelper.applyMirrorFaceCulling();
        }
    }
}
