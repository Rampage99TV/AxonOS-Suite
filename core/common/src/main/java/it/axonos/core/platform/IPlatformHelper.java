package it.axonos.core.platform;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

 
public interface IPlatformHelper {

     
    String getPlatformName();

     
    boolean isModLoaded(String modId);

     
    List<ModInfo> getLoadedMods();

     
    default Optional<ModInfo> getModInfo(String modId) {
        return getLoadedMods().stream().filter(mod -> mod.modId().equals(modId)).findFirst();
    }

     
    boolean isClientSide();

     
    boolean isDevelopmentEnvironment();

     
    Path getConfigDir();

     
    default String getEnvironmentName() {
        return isDevelopmentEnvironment() ? "development" : "production";
    }

     
    default Path getModuleConfigDir(String moduleName) {
        return getConfigDir().resolve("axonos").resolve(moduleName);
    }
}
