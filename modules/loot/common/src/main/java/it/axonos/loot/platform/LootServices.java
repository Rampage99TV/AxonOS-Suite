package it.axonos.loot.platform;

import it.axonos.loot.AxonLootCommon;

import java.util.ServiceLoader;

 
public final class LootServices {

    public static final ILootPlatformHelper PLATFORM = load(ILootPlatformHelper.class);

    private LootServices() {
    }

    private static <T> T load(Class<T> serviceClass) {
        T service = ServiceLoader.load(serviceClass, LootServices.class.getClassLoader())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("No implementation found for service " + serviceClass.getName()));
        AxonLootCommon.LOGGER.debug("Loaded {} for service {}", service.getClass().getName(), serviceClass.getName());
        return service;
    }
}
