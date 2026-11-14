package qouteall.imm_ptl.core.compat.sodium_compatibility;

import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.render.viewport.frustum.Frustum;
import net.caffeinemc.mods.sodium.client.util.GameRendererStorage;
import net.caffeinemc.mods.sodium.client.world.LevelRendererExtension;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import org.jetbrains.annotations.Nullable;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3d;
import qouteall.imm_ptl.core.compat.mixin.sodium.IESodiumViewport;
import qouteall.imm_ptl.core.render.FrustumCuller;

import java.util.ArrayList;

/**
 * Portal views with Sodium 0.9.
 * <p>
 * Sodium culls asynchronously with cull trees cached for one camera per renderer (dimension).
 * The main view keeps that unchanged. A portal view culls synchronously instead
 * (see {@link IESodiumRenderSectionManager#ip_setupPortalView}). When the portal view uses the renderer
 * of a view that is still being drawn (same dimension, mirrors, nested portals), that outer view's
 * render lists, cull tree, task list and fog are swapped out and back,
 * and the regions get separate render lists per nesting depth (see MixinSodiumRenderRegion).
 */
@Environment(EnvType.CLIENT)
public final class SodiumPortalViews {
    public record View(
        SodiumWorldRenderer renderer, boolean shared,
        @Nullable IESodiumWorldRenderer.OuterState outerState, Matrix4f outerProjection
    ) {}

    private static final ArrayList<View> views = new ArrayList<>();

    // the renderer of the view that renders the outermost portal (the player's dimension)
    @Nullable
    private static SodiumWorldRenderer mainRenderer;

    public static View enter(LevelRenderer levelRenderer, LevelRenderer outerLevelRenderer) {
        if (views.isEmpty()) {
            mainRenderer = getRenderer(outerLevelRenderer);
        }
        SodiumWorldRenderer renderer = getRenderer(levelRenderer);
        boolean shared = renderer == mainRenderer || views.stream().anyMatch(v -> v.renderer() == renderer);
        View view = new View(
            renderer, shared,
            ((IESodiumWorldRenderer) renderer).ip_enterPortalView(shared),
            new Matrix4f(getProjectionStorage())
        );
        views.add(view);
        return view;
    }

    public static void exit(View view) {
        if (views.isEmpty() || views.getLast() != view) {
            throw new IllegalStateException("Sodium portal views exited out of order");
        }
        views.removeLast();
        ((IESodiumWorldRenderer) view.renderer()).ip_exitPortalView(view.outerState());
        getProjectionStorage().set(view.outerProjection());
        if (views.isEmpty()) {
            mainRenderer = null;
        }
    }

    @Nullable
    public static View getCurrentView() {
        return views.isEmpty() ? null : views.getLast();
    }

    // 0 in the main view
    public static int getDepth() {
        return views.size();
    }

    /**
     * Sodium draws the terrain with the projection it captured in GameRenderer.renderLevel.
     * A portal view needs its own projection (with the oblique near plane that clips the content before the portal).
     */
    public static void setProjection(Matrix4f projection) {
        getProjectionStorage().set(projection);
    }

    // ponytail: writes into Sodium's captured projection (a mutable Matrix4f behind Matrix4fc),
    // add a mixin into Sodium's GameRendererMixin target if Sodium makes it immutable
    private static Matrix4f getProjectionStorage() {
        return (Matrix4f) ((GameRendererStorage) Minecraft.getInstance().gameRenderer).sodium$getProjectionMatrix();
    }

    private static SodiumWorldRenderer getRenderer(LevelRenderer levelRenderer) {
        return ((LevelRendererExtension) levelRenderer).sodium$getWorldRenderer();
    }

    /**
     * The viewport with the portal shape culling of {@link FrustumCuller} on top of the frustum.
     */
    public static Viewport withPortalCulling(Viewport viewport) {
        CameraTransform transform = viewport.getTransform();
        FrustumCuller culler = new FrustumCuller();
        culler.update(transform.x, transform.y, transform.z);
        return new Viewport(
            new PortalCullingFrustum(((IESodiumViewport) (Object) viewport).ip_getFrustum(), culler),
            new Vector3d(transform.x, transform.y, transform.z)
        );
    }

    /**
     * The coordinates are relative to the camera.
     */
    private record PortalCullingFrustum(Frustum frustum, FrustumCuller culler) implements Frustum {
        private static final float SECTION_RADIUS = Viewport.CHUNK_SECTION_PADDED_RADIUS;

        @Override
        public boolean testAab(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
            return frustum.testAab(minX, minY, minZ, maxX, maxY, maxZ) &&
                !culler.canDetermineInvisibleWithCameraCoord(minX, minY, minZ, maxX, maxY, maxZ);
        }

        @Override
        public int intersectAab(float minX, float minY, float minZ, float maxX, float maxY, float maxZ) {
            int result = frustum.intersectAab(minX, minY, minZ, maxX, maxY, maxZ);
            if (result >= 0) {
                return result; // outside a frustum plane
            }
            if (culler.canDetermineInvisibleWithCameraCoord(minX, minY, minZ, maxX, maxY, maxZ)) {
                return FrustumIntersection.PLANE_NX;
            }
            // never fully inside, so the sections in it are tested against the portal shape too
            return FrustumIntersection.INTERSECT;
        }

        @Override
        public boolean testSection(float x, float y, float z) {
            return frustum.testSection(x, y, z) && !culler.canDetermineInvisibleWithCameraCoord(
                x - SECTION_RADIUS, y - SECTION_RADIUS, z - SECTION_RADIUS,
                x + SECTION_RADIUS, y + SECTION_RADIUS, z + SECTION_RADIUS
            );
        }

        @Override
        public boolean testSectionExpanded(float x, float y, float z, float extend) {
            float r = SECTION_RADIUS + extend;
            return frustum.testSectionExpanded(x, y, z, extend) &&
                !culler.canDetermineInvisibleWithCameraCoord(x - r, y - r, z - r, x + r, y + r, z + r);
        }
    }
}
