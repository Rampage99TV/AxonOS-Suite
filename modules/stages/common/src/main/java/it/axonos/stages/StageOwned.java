package it.axonos.stages;

import it.axonos.stages.model.StageDefinition;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;


public interface StageOwned {

    @Nullable
    UUID axonos_stages$getOwner();

    void axonos_stages$setOwner(UUID owner);

    void axonos_stages$setBlocked(StageDefinition stage, ItemStack input);

    @Nullable
    StageDefinition axonos_stages$getBlocked();
}
