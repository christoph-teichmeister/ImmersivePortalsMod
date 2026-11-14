package qouteall.imm_ptl.core.compat.mixin.iris;

import net.irisshaders.iris.gl.texture.DepthBufferFormat;
import net.irisshaders.iris.shaderpack.properties.PackDirectives;
import net.irisshaders.iris.targets.RenderTargets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//? if >=26.3 {
import com.mojang.renderpearl.api.textures.GpuTexture;
//?} else {
/*import com.mojang.blaze3d.textures.GpuTexture;
*///?}
//? if <26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.textures.TextureFormat;
*///?}

@Mixin(value = RenderTargets.class, remap = false)
public class MixinIrisRenderTargets {
    @Shadow
    private GpuTexture currentDepthTexture;

    @Shadow
    private int cachedDepthBufferVersion;

    /**
     * Iris notices a new depth texture of the main target by the depth buffer version of the target,
     * which each RenderTarget counts on its own. IP renders GUI portal views with another target as the main target,
     * so Iris must also compare the texture, or its framebuffers keep the depth texture of the other target.
     */
    @Inject(method = "resizeIfNeeded", at = @At("HEAD"))
    private void ip_onResizeIfNeeded(
        int newDepthBufferVersion, GpuTexture newDepthTexture, int newWidth, int newHeight,
        DepthBufferFormat newDepthFormat, PackDirectives packDirectives, CallbackInfoReturnable<Boolean> cir
    ) {
        if (newDepthTexture != currentDepthTexture) {
            cachedDepthBufferVersion = Integer.MIN_VALUE;
        }
    }

    /**
     * 26.1.x: IP stores DEPTH32 textures as GL_DEPTH32F_STENCIL8 (MixinGlDevice_Stencil). Iris reads that GL format
     * from the main target and has no texture format for it (null), so a shaderpack failed to load.
     * With IP, DEPTH32 is exactly that format. 26.2+: Iris maps the format itself, nothing to do.
     * (IrisFabricHelpers, which does the mapping, is loaded before mixins apply.)
     */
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
