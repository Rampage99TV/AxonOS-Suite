package it.axonos.recipes.neoforge;

import it.axonos.recipes.AxonRecipesCommon;
import it.axonos.recipes.client.AxonRecipesClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;


@Mod(value = AxonRecipesCommon.MOD_ID, dist = Dist.CLIENT)
public final class AxonRecipesNeoForgeClient {

    public AxonRecipesNeoForgeClient() {
        AxonRecipesClient.init();
    }
}
