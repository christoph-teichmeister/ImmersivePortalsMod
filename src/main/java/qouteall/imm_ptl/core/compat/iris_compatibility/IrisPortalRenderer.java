package qouteall.imm_ptl.core.compat.iris_compatibility;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import qouteall.imm_ptl.core.CHelper;
import qouteall.imm_ptl.core.ducks.IEMinecraftClient;
import qouteall.imm_ptl.core.portal.Portal;
import qouteall.imm_ptl.core.portal.PortalRenderInfo;
import qouteall.imm_ptl.core.render.FrontClipping;
import qouteall.imm_ptl.core.render.GpuHelper;
import qouteall.imm_ptl.core.render.MyRenderHelper;
import qouteall.imm_ptl.core.render.SecondaryFrameBuffer;
import qouteall.imm_ptl.core.render.ViewAreaRenderer;
import qouteall.imm_ptl.core.render.context_management.PortalRendering;
import qouteall.imm_ptl.core.render.renderer.PortalRenderer;
import qouteall.imm_ptl.core.render.renderer.RendererUsingStencil;

import java.util.ArrayList;
import java.util.List;

/**
 * The portal renderer while an Iris shaderpack is on.
 * <p>
 * Iris runs its whole pipeline in every level render (shadow pass, gbuffers, composites, final pass into the
 * main target), so a portal view cannot render in the middle of another view like {@link RendererUsingStencil}.
 * Here a view renders its portals after its level render has finished: its finished image is copied to the
 * framebuffer of its portal layer, each visible portal's view renders as a complete Iris frame into the main
 * target and is drawn onto the portal area of that copy, then the copy goes back to the main target.
 * <p>
 * Every portal view runs the shadow pass and the composites again, and Iris's previous-frame uniforms
 * see the portal cameras (TAA and motion blur smear around portals).
 * Translucent things in front of a portal hide it (they are in the depth the portal area is tested against).
 */
public class IrisPortalRenderer extends PortalRenderer {
    public static final IrisPortalRenderer instance = new IrisPortalRenderer();

    // the image of the view of each portal layer while its portals are rendered
    private final List<SecondaryFrameBuffer> layerFrameBuffers = new ArrayList<>();

    @Override
    public void onBeforeTranslucentRendering(Matrix4f modelView) {

    }

    /**
     * Called at the end of every level render, the outer view's and each portal view's.
     */
    @Override
    public void onAfterTranslucentRendering(Matrix4f modelView) {
        List<Portal> portals = getPortalsToRender(modelView);
        if (portals.isEmpty()) {
            return;
        }

        int layer = PortalRendering.getPortalLayer();
        while (layerFrameBuffers.size() <= layer) {
            layerFrameBuffers.add(new SecondaryFrameBuffer());
        }
        SecondaryFrameBuffer layerFrameBuffer = layerFrameBuffers.get(layer);
        layerFrameBuffer.prepare();

        RenderTarget mainTarget = GpuHelper.getMainTarget();
        copyColorAndDepth(mainTarget, layerFrameBuffer.fb);
        for (Portal portal : portals) {
            renderPortal(portal, modelView, mainTarget, layerFrameBuffer.fb);
        }
        copyColorAndDepth(layerFrameBuffer.fb, mainTarget);
    }

    private void renderPortal(Portal portal, Matrix4f modelView, RenderTarget mainTarget, RenderTarget layerTarget) {
        if (RendererUsingStencil.shouldSkipRenderingInsideFuseViewPortal(portal)) {
            return;
        }

        // beyond the portal layer limit the portal area is black, like with the stencil renderer
        boolean tooDeep = PortalRendering.getPortalLayer() >= PortalRendering.getMaxPortalLayer();

        // IP's drawing helpers draw into the main target
        setMainTarget(layerTarget);
        FrontClipping.updateInnerClipping(modelView);
        boolean visible = PortalRenderInfo.renderAndDecideVisibility(portal, () -> {
            ViewAreaRenderer.renderPortalArea(
                portal, Vec3.ZERO, modelView,
                true, tooDeep, false, true
            );
        });
        setMainTarget(mainTarget);

        if (!visible || tooDeep) {
            return;
        }

        PortalRendering.pushPortalLayer(portal);
        renderPortalContent(portal);
        PortalRendering.popPortalLayer();

        // the main target holds the portal view now, draw it onto the portal area (this writes the portal's depth,
        // so the farther portals behind it stay hidden)
        setMainTarget(layerTarget);
        // see ViewAreaRenderer: depth clamp keeps the area when the camera touches the portal
        boolean depthClamp = !PortalRendering.isRendering();
        if (depthClamp) {
            CHelper.enableDepthClamp();
        }
        MyRenderHelper.drawPortalAreaWithFramebuffer(portal, mainTarget, modelView);
        if (depthClamp) {
            CHelper.disableDepthClamp();
        }
        setMainTarget(mainTarget);
    }

    private static void setMainTarget(RenderTarget target) {
        ((IEMinecraftClient) client).ip_setFrameBuffer(target);
    }

    private static void copyColorAndDepth(RenderTarget from, RenderTarget to) {
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        encoder.copyTextureToTexture(from.getColorTexture(), to.getColorTexture(), 0, 0, 0, 0, 0, from.width, from.height);
        encoder.copyTextureToTexture(from.getDepthTexture(), to.getDepthTexture(), 0, 0, 0, 0, 0, from.width, from.height);
    }

    @Override
    public void onHandRenderingEnded() {

    }

    @Override
    public void prepareRendering() {
        GL11.glDisable(GL11.GL_STENCIL_TEST);
    }

    @Override
    public void finishRendering() {

    }

    @Override
    public void renderPortalInEntityRenderer(Portal portal) {

    }

    @Override
    public boolean replaceFrameBufferClearing() {
        return false;
    }
}
