package qouteall.imm_ptl.core.compat.mixin.sodium;

import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderList;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.imm_ptl.core.compat.sodium_compatibility.SodiumPortalViews;

import java.util.ArrayList;

@Mixin(value = RenderRegion.class, remap = false)
public class MixinSodiumRenderRegion {
    @Unique
    private final ArrayList<ChunkRenderList> ip_portalViewRenderLists = new ArrayList<>();

    /**
     * A region has one render list that the visible section collection resets and fills each time.
     * A portal view would overwrite the list of the outer view that is still being drawn
     * (or reused next frame), so each portal nesting depth has its own list.
     */
    @Inject(method = "getRenderList", at = @At("HEAD"), cancellable = true)
    private void ip_onGetRenderList(CallbackInfoReturnable<ChunkRenderList> cir) {
        int depth = SodiumPortalViews.getDepth();
        if (depth == 0) {
            return;
        }
        while (ip_portalViewRenderLists.size() < depth) {
            ip_portalViewRenderLists.add(new ChunkRenderList((RenderRegion) (Object) this));
        }
        cir.setReturnValue(ip_portalViewRenderLists.get(depth - 1));
    }
}
