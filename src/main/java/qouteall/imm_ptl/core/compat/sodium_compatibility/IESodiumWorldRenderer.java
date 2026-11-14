package qouteall.imm_ptl.core.compat.sodium_compatibility;

import net.caffeinemc.mods.sodium.client.util.FogParameters;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public interface IESodiumWorldRenderer {
    record OuterState(IESodiumRenderSectionManager.ViewState view, FogParameters fogParameters, Vec3 cameraPos) {}

    /**
     * @param shared an outer view of this renderer is half drawn (it renders the portal), keep its state
     * @return the outer view's state for {@link #ip_exitPortalView} (null if not shared)
     */
    @Nullable
    OuterState ip_enterPortalView(boolean shared);

    void ip_exitPortalView(@Nullable OuterState outerState);
}
