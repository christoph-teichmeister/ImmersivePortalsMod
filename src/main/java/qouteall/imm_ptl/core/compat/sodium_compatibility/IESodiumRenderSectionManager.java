package qouteall.imm_ptl.core.compat.sodium_compatibility;

import net.caffeinemc.mods.sodium.client.render.chunk.UniformBufferManager;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.DeferredTaskList;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import net.caffeinemc.mods.sodium.client.render.chunk.occlusion.SectionTree;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.util.FogParameters;

public interface IESodiumRenderSectionManager {
    /**
     * The visibility result of a view: what it draws, culls entities with and builds next.
     */
    record ViewState(SortedRenderLists renderLists, SectionTree renderTree, DeferredTaskList taskLists) {}

    ViewState ip_getViewState();

    void ip_setViewState(ViewState state);

    void ip_setupPortalView(
        Viewport viewport, FogParameters fogParameters, boolean shared, boolean updateChunksImmediately,
        UniformBufferManager uniformBufferManager
    );
}
