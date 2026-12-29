package it.axonos.keybinds;

import com.mojang.logging.LogUtils;
import it.axonos.core.history.AxonHistory;
import it.axonos.core.platform.Services;
import it.axonos.keybinds.model.KeybindHistory;
import it.axonos.keybinds.platform.KeybindServices;
import it.axonos.keybinds.profile.ProfileManager;
import org.slf4j.Logger;

 
public final class AxonKeybindsCommon {

    public static final String MOD_ID = "axonos_keybinds";
    public static final String MOD_NAME = "AxonOS Keybinds";
     
    public static final String MODULE_NAME = "keybinds";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static boolean initialized;
    private static boolean started;

    private AxonKeybindsCommon() {
    }

     
    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        AxonHistory.local().register(new KeybindHistory());
        LOGGER.info("{} initializing on {} (keybind helper: {}, config: {})",
            MOD_NAME,
            Services.PLATFORM.getPlatformName(),
            KeybindServices.PLATFORM.getClass().getSimpleName(),
            Services.PLATFORM.getModuleConfigDir(MODULE_NAME));
    }

     
    public static void onClientStarted() {
        if (started) {
            return;
        }
        started = true;
        try {
            ProfileManager.get().applyDefaultsIfNeeded();
        } catch (RuntimeException e) {
            LOGGER.error("Could not apply the modpack keybind defaults", e);
        }
    }
}
