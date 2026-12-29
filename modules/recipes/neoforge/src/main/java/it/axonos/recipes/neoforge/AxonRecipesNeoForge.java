package it.axonos.recipes.neoforge;

import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.server.RecipesCommand;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;


@Mod(AxonRecipesCommon.MOD_ID)
public final class AxonRecipesNeoForge {

    public AxonRecipesNeoForge(IEventBus modEventBus) {
        AxonRecipesCommon.init();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> RecipesCommand.register(event.getDispatcher()));
    }
}
