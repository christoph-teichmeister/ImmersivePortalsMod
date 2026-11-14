package qouteall.imm_ptl.core.compat.mixin.iris;

import net.irisshaders.iris.targets.RenderTargets;
import org.spongepowered.asm.mixin.Mixin;
//? if <26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.textures.TextureFormat;
import org.spongepowered.asm.mixin.injection.At;
*///?}

/**
 * 26.1.x: IP stores DEPTH32 textures as GL_DEPTH32F_STENCIL8 (MixinGlDevice_Stencil). Iris reads that GL format
 * from the main target and has no texture format for it (null), so a shaderpack failed to load.
 * With IP, DEPTH32 is exactly that format. 26.2+: Iris maps the format itself, nothing to do.
 * (IrisFabricHelpers, which does the mapping, is loaded before mixins apply.)
 */
@Mixin(value = RenderTargets.class, remap = false)
public class MixinIrisRenderTargets {
    //? if <26.2 {
    /*@ModifyExpressionValue(
        method = "<init>",
        at = @At(
            value = "INVOKE",
            target = "Lnet/irisshaders/iris/platform/IrisPlatformHelpers;mojangDepthFormat(Lnet/irisshaders/iris/gl/texture/DepthBufferFormat;)Lcom/mojang/blaze3d/textures/TextureFormat;"
        )
    )
    private TextureFormat fixStencilDepthFormat(TextureFormat format) {
        return format == null ? TextureFormat.DEPTH32 : format;
    }
    *///?}
}
