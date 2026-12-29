package it.axonos.check.neoforge;

import it.axonos.check.AxonCheckCommon;
import it.axonos.check.server.CheckCommand;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;


@Mod(AxonCheckCommon.MOD_ID)
public final class AxonCheckNeoForge {

    public AxonCheckNeoForge() {
        AxonCheckCommon.init();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> CheckCommand.register(event.getDispatcher()));
    }
}
