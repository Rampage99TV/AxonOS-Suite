package it.axonos.recipes.client.screen;

import it.axonos.recipes.data.RecipeKind;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

 
public record BrowserEntry(Identifier id, @Nullable RecipeKind kind, ItemStack icon, String name,
                           boolean custom, boolean disabled, @Nullable RecipeHolder<?> holder, String typeId,
                           boolean special) {

     
    public boolean isModdedType() {
        return kind == RecipeKind.MODDED || (kind == null && !typeId.isEmpty());
    }

     
    public boolean isReadOnly() {
        return special || (kind == null && !typeId.isEmpty() && holder == null && !custom);
    }

    public boolean isVanillaNamespace() {
        return "minecraft".equals(id.getNamespace());
    }

    public boolean isCooking() {
        return kind != null && kind.isCooking();
    }

    public boolean isCrafting() {
        return kind != null && kind.isCrafting();
    }

     
    public boolean matches(String query) {
        if (query.isEmpty()) {
            return true;
        }
        String q = query.toLowerCase(java.util.Locale.ROOT);
        return name.toLowerCase(java.util.Locale.ROOT).contains(q) || id.toString().contains(q) || typeId.contains(q);
    }

     
    @Override
    public boolean equals(Object other) {
        return other instanceof BrowserEntry entry && entry.id.equals(id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
