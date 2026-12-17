package it.axonos.recipes.client.preview;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

 
public interface RecipePreview {

    int width();

    int height();

     
    void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick);

     
    List<PreviewSlot> slots();

     
    @Nullable
    default PreviewSlot slotAt(double x, double y) {
        for (PreviewSlot slot : slots()) {
            if (slot.contains(x, y)) {
                return slot;
            }
        }
        return null;
    }
}
