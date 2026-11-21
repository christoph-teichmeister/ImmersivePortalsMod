package qouteall.dimlib.mixin.common;

import com.google.common.collect.Maps;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.thread.ReentrantBlockableEventLoop;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.SavedDataStorage;
import org.apache.commons.lang3.Validate;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import qouteall.dimlib.api.DimensionAPI;
import qouteall.dimlib.ducks.IMinecraftServer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Mixin(MinecraftServer.class)
public abstract class MixinMinecraftServer
    extends ReentrantBlockableEventLoop<TickTask> implements IMinecraftServer {
    
    public MixinMinecraftServer(String name, boolean propagatesCrashes) {
        super(name, propagatesCrashes);
        throw new RuntimeException();
    }
    
    @Mutable
    @Shadow
    @Final
    private Map<ResourceKey<Level>, ServerLevel> levels;
    
    @Shadow
    public abstract boolean isStopped();
    
    @Shadow
    public abstract boolean isDedicatedServer();
    
    @Shadow
    @Final
    protected LevelStorageSource.LevelStorageAccess storageSource;
    
    @Shadow
    @Final
    private Executor executor;
    
    @Shadow
    protected abstract void waitUntilNextTick();
    
    @Shadow
    protected abstract boolean pollTask();
    
    @Unique
    private boolean ip_canDirectlyRegisterDimension = false;
    
    @Unique
    private boolean ip_finishedCreatingWorlds = false;
    
    @Unique
    private List<Runnable> dimlib_taskList;
    
    @Inject(method = "Lnet/minecraft/server/MinecraftServer;createLevels()V", at = @At("HEAD"))
    private void onBeforeCreateWorlds(CallbackInfo ci) {
        Validate.isTrue(
            !ip_canDirectlyRegisterDimension, "invalid server initialization status"
        );
        ip_canDirectlyRegisterDimension = true;
        
        DimensionAPI.SERVER_DIMENSIONS_LOAD_EVENT.invoker().run(
            (MinecraftServer) (Object) this
        );
        
        ip_canDirectlyRegisterDimension = false;
    }
    
    @Inject(
        method = "Lnet/minecraft/server/MinecraftServer;createLevels()V",
        at = @At("RETURN")
    )
    private void onFinishedLoadingAllWorlds(
        CallbackInfo ci
    ) {
        ip_finishedCreatingWorlds = true;
    }
    
    /**
     * 26.1 moved WorldGenSettings out of level.dat into a SavedData that is a snapshot taken at load.
     * 1.21.1 encoded the live LEVEL_STEM registry on every level.dat save, which is how dimensions
     * added or removed through {@link DimensionAPI} persisted. Refresh the snapshot before saving.
     */
    @Inject(method = "saveAllChunks", at = @At("HEAD"))
    private void dimlib_onSaveAllChunks(
        boolean silent, boolean flush, boolean force, CallbackInfoReturnable<Boolean> cir
    ) {
        MinecraftServer server = (MinecraftServer) (Object) this;
        SavedDataStorage storage = server.getDataStorage();
        WorldGenSettings saved = storage.get(WorldGenSettings.TYPE);
        Registry<LevelStem> levelStems = server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM);
        if (saved.dimensions().dimensions().keySet().equals(levelStems.registryKeySet())) {
            return;
        }
        // not WorldGenSettings.of(): its listElements() hits the null slot dimlib_forceRemove leaves in byId
        Map<ResourceKey<LevelStem>, LevelStem> dimensions = levelStems.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        storage.set(WorldGenSettings.TYPE, new WorldGenSettings(saved.options(), new WorldDimensions(dimensions)));
    }
    
    @Override
    public void dimlib_addDimensionToWorldMap(ResourceKey<Level> dim, ServerLevel world) {
        // use read-copy-update to avoid concurrency issues
        LinkedHashMap<ResourceKey<Level>, ServerLevel> newMap =
            Maps.<ResourceKey<Level>, ServerLevel>newLinkedHashMap();
        
        Map<ResourceKey<Level>, ServerLevel> oldMap = this.levels;
        
        newMap.putAll(oldMap);
        newMap.put(dim, world);
        
        this.levels = newMap;
    }
    
    @Override
    public void dimlib_removeDimensionFromWorldMap(ResourceKey<Level> dimension) {
        // use read-copy-update to avoid concurrency issues
        LinkedHashMap<ResourceKey<Level>, ServerLevel> newMap =
            Maps.<ResourceKey<Level>, ServerLevel>newLinkedHashMap();
        
        Map<ResourceKey<Level>, ServerLevel> oldMap = this.levels;
        
        for (Map.Entry<ResourceKey<Level>, ServerLevel> entry : oldMap.entrySet()) {
            if (entry.getKey() != dimension) {
                newMap.put(entry.getKey(), entry.getValue());
            }
        }
        
        this.levels = newMap;
    }
    
    @Override
    public boolean dimlib_getCanDirectlyRegisterDimensions() {
        return ip_canDirectlyRegisterDimension;
    }
    
    @Override
    public boolean dimlib_getIsFinishedCreatingWorlds() {
        return ip_finishedCreatingWorlds;
    }
    
    @Override
    public LevelStorageSource.LevelStorageAccess dimlib_getStorageSource() {
        return storageSource;
    }
    
    @Override
    public Executor dimlib_getExecutor() {
        return executor;
    }
    
    @Override
    public void dimlib_waitUntilNextTick() {
        Validate.isTrue(!runningTask());
        
        waitUntilNextTick();
    }
    
    @Override
    public boolean dimlib_pollTask() {
        return pollTask();
    }
    
    @Override
    public void dimlib_addTask(Runnable task) {
        if (dimlib_taskList == null) {
            dimlib_taskList = new ArrayList<>();
        }
        
        dimlib_taskList.add(task);
    }
    
    @Override
    public void dimlib_processTasks() {
        if (dimlib_taskList != null) {
            for (Runnable task : dimlib_taskList) {
                task.run();
            }
            dimlib_taskList = null;
        }
    }
}
