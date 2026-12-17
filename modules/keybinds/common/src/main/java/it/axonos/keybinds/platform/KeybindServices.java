package it.axonos.keybinds.platform;

import java.util.ServiceLoader;

 
public final class KeybindServices {

     
    public static final IKeybindPlatformHelper PLATFORM = load(IKeybindPlatformHelper.class);

    private KeybindServices() {
    }

    private static <T> T load(Class<T> serviceClass) {
        return ServiceLoader.load(serviceClass, serviceClass.getClassLoader())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException(
                "No implementation found for service " + serviceClass.getName()));
    }
}
