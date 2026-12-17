package it.axonos.core.platform;

import it.axonos.core.AxonCoreCommon;
import it.axonos.core.network.INetworkHelper;

import java.util.ServiceLoader;

 
public final class Services {

     
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);

     
    public static final INetworkHelper NETWORK = load(INetworkHelper.class);

    private Services() {
    }

     
    public static <T> T load(Class<T> serviceClass) {
        T service = ServiceLoader.load(serviceClass, Services.class.getClassLoader())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException(
                "No implementation found for service " + serviceClass.getName()));
        AxonCoreCommon.LOGGER.debug("Loaded {} for service {}", service.getClass().getName(), serviceClass.getName());
        return service;
    }
}
