package it.axonos.loot.fabric.platform;

import it.axonos.loot.platform.ILootPlatformHelper;
import it.axonos.loot.runtime.LootTableTransformer;
import it.axonos.loot.storage.LootStorageManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.level.storage.loot.LootPool;

import java.util.List;

 
public final class FabricLootPlatformHelper implements ILootPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public void registerLootHooks() {
         
        ServerLifecycleEvents.START_DATA_PACK_RELOAD.register((server, resourceManager) -> LootStorageManager.invalidate());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> LootStorageManager.invalidate());
        LootTableEvents.ALL_LOADED.register((resourceManager, lootRegistry) -> LootStorageManager.invalidate());

         
        LootTableEvents.REPLACE.register((key, original, source, registries) ->
            LootTableTransformer.replace(key.identifier(), original, registries));

         
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            List<LootPool> pools = LootTableTransformer.additionalPools(key.identifier(), tableBuilder::build, registries);
            if (!pools.isEmpty()) {
                tableBuilder.pools(pools);
            }
        });
    }
}
