package it.axonos.core.fabric.platform;

import it.axonos.core.platform.IPlatformHelper;
import it.axonos.core.platform.ModInfo;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;

 
public final class FabricPlatformHelper implements IPlatformHelper {

    @Override
    public String getPlatformName() {
        return "Fabric";
    }

    @Override
    public boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    @Override
    public List<ModInfo> getLoadedMods() {
        return FabricLoader.getInstance().getAllMods().stream()
            .map(mod -> mod.getMetadata())
            .map(meta -> new ModInfo(meta.getId(), meta.getName(), meta.getVersion().getFriendlyString()))
            .sorted(Comparator.comparing(ModInfo::modId))
            .toList();
    }

    @Override
    public boolean isClientSide() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    @Override
    public Path getConfigDir() {
        return FabricLoader.getInstance().getConfigDir();
    }
}
