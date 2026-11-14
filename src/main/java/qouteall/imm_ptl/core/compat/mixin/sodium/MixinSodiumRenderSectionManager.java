package qouteall.imm_ptl.core.compat.mixin.sodium;

import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager;
import net.caffeinemc.mods.sodium.client.render.chunk.async.CullTask;
import net.caffeinemc.mods.sodium.client.render.chunk.compile.executor.ChunkJobCollector;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.DeferredTaskList;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import net.caffeinemc.mods.sodium.client.render.chunk.occlusion.SectionTree;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import qouteall.imm_ptl.core.compat.sodium_compatibility.IESodiumRenderSectionManager;

@Mixin(value = RenderSectionManager.class, remap = false)
public abstract class MixinSodiumRenderSectionManager implements IESodiumRenderSectionManager {
    @Shadow
    private SortedRenderLists renderLists;

    @Shadow
    private SectionTree renderTree;

    @Shadow
    private DeferredTaskList taskLists;

    @Shadow
    private ChunkJobCollector lastBlockingCollector;

    @Shadow
    private CullTask pendingTask;

    @Shadow
    private void consumeCullTaskResults(boolean waitForCompletion) {}

    @Shadow
    private void renderOutOfGraph(Viewport viewport, FogParameters fogParameters) {}

    @Override
    public ViewState ip_getViewState() {
        return new ViewState(renderLists, renderTree, taskLists);
    }

    @Override
    public void ip_setViewState(ViewState state) {
        renderLists = state.renderLists();
        renderTree = state.renderTree();
        taskLists = state.taskLists();
    }

    /**
     * The terrain setup of a portal view. Instead of the asynchronous occlusion culling with cached cull trees
     * (one camera per renderer), it collects the sections in the frustum and render distance synchronously
     * (Sodium's out-of-graph path). There is no occlusion culling in portal views,
     * the portal shape culling of the viewport limits the sections.
     */
    @Override
    public void ip_setupPortalView(
        Viewport viewport, FogParameters fogParameters, boolean shared, boolean updateChunksImmediately,
        UniformBufferManager uniformBufferManager
    ) {
        RenderSectionManager self = (RenderSectionManager) (Object) this;
        self.prepareRender();
        if (shared) {
            // an outer view of this renderer is half drawn: no chunk events or uploads,
            // only schedule the builds this view needs (the outer view uploads them next frame)
            renderOutOfGraph(viewport, fogParameters);
            ChunkJobCollector outerCollector = lastBlockingCollector;
            lastBlockingCollector = null;
            self.updateChunks(viewport, false);
            lastBlockingCollector = outerCollector;
        }
        else {
            // ends the safe read phase of a cull task from when this was the player's dimension
            if (pendingTask != null && pendingTask.isDone()) {
                consumeCullTaskResults(false);
            }
            self.cleanupAndFlip(uniformBufferManager);
            self.updateChunks(viewport, updateChunksImmediately);
            self.processChunkBuilds(viewport, uniformBufferManager);
            renderOutOfGraph(viewport, fogParameters);
        }
        self.tickVisibleRenders();
    }
}
