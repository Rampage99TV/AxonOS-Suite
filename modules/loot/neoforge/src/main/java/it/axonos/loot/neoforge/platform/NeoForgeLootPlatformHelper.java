package it.axonos.loot.neoforge.platform;

import it.axonos.loot.platform.ILootPlatformHelper;
import it.axonos.loot.runtime.LootTableTransformer;
import it.axonos.loot.storage.LootStorageManager;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

 
public final class NeoForgeLootPlatformHelper implements ILootPlatformHelper {

    @Override
    public String getPlatformName() {
        return "NeoForge";
    }

    @Override
    public void registerLootHooks() {
         
         
        NeoForge.EVENT_BUS.addListener((AddServerReloadListenersEvent event) -> LootStorageManager.invalidate());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> LootStorageManager.invalidate());
         
        NeoForge.EVENT_BUS.addListener(this::onLootTableLoad);
    }

    private void onLootTableLoad(LootTableLoadEvent event) {
        LootTable replaced;
        if (LootStorageManager.snapshot().isDisabled(event.getName())) {
             
             
            LootTableTransformer.rememberOriginal(event.getName(), event.getTable(), event.getRegistries());
            replaced = LootTable.lootTable().setParamSet(event.getTable().getParamSet()).build();
        } else {
            replaced = LootTableTransformer.apply(event.getName(), event.getTable(), event.getRegistries());
        }
        if (replaced != null) {
             
            replaced.setLootTableId(event.getName());
            event.setTable(replaced);
        }
    }
}
