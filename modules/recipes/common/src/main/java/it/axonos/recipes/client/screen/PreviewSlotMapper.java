package it.axonos.recipes.client.screen;

import com.google.gson.JsonObject;
import it.axonos.recipes.client.preview.PreviewSlot;
import it.axonos.recipes.client.preview.RecipePreview;
import it.axonos.recipes.schema.RecipeSchema;
import it.axonos.recipes.schema.SlotModel;
import it.axonos.recipes.schema.SlotSpec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

 
public final class PreviewSlotMapper {

     
    public record Target(SlotModel model, int index) {
    }

    private record Value(SlotModel model, int index, Set<Item> items, boolean fluid) {
    }

    private PreviewSlotMapper() {
    }

    @Nullable
    public static Target map(RecipePreview preview, PreviewSlot clicked, JsonObject raw, RecipeSchema schema) {
        SlotSpec.Role role = clicked.output() ? SlotSpec.Role.RESULT : SlotSpec.Role.INGREDIENT;
        List<SlotModel> models = new ArrayList<>();
        List<Value> values = new ArrayList<>();
        for (SlotSpec spec : schema.slots()) {
            if (spec.role() != role) {
                continue;
            }
            SlotModel model = new SlotModel(raw, spec);
            models.add(model);
            for (int i = 0; i < model.size(); i++) {
                String value = model.get(i);
                if (value.isEmpty()) {
                    continue;
                }
                boolean fluid = model.isFluid(i);
                values.add(new Value(model, i, fluid ? Set.of() : new HashSet<>(IngredientView.items(value)), fluid));
            }
        }
        if (clicked.isEmpty()) {
            return emptyTarget(models, false);
        }
        List<PreviewSlot> sameRole = preview.slots().stream().filter(s -> s.output() == clicked.output() && !s.isEmpty()).toList();
        if (clicked.fluid()) {
            List<Value> fluids = values.stream().filter(Value::fluid).toList();
            int rank = rankOf(sameRole, clicked, PreviewSlot::fluid);
            return rank < fluids.size() ? new Target(fluids.get(rank).model(), fluids.get(rank).index()) : emptyTarget(models, true);
        }
        Set<Item> shown = itemsOf(clicked);
         
        List<Value> exact = values.stream().filter(v -> !v.fluid() && v.items().equals(shown)).toList();
        List<Value> candidates = !exact.isEmpty() ? exact
            : values.stream().filter(v -> !v.fluid() && v.items().stream().anyMatch(shown::contains)).toList();
        if (candidates.isEmpty()) {
            return null;
        }
        int rank = rankOf(sameRole, clicked, s -> !s.fluid() && itemsOf(s).equals(shown));
        Value value = candidates.get(Math.min(rank, candidates.size() - 1));
        return new Target(value.model(), value.index());
    }

     
    @Nullable
    private static Target emptyTarget(List<SlotModel> models, boolean fluid) {
        for (SlotModel model : models) {
            if (fluid && !model.spec().allowsFluids()) {
                continue;
            }
            if (model.spec().isList() ? model.canAdd() : model.get(0).isEmpty()) {
                return new Target(model, model.spec().isList() ? model.size() : 0);
            }
        }
        return null;
    }

     
    private static int rankOf(List<PreviewSlot> slots, PreviewSlot clicked, java.util.function.Predicate<PreviewSlot> same) {
        int rank = 0;
        for (PreviewSlot slot : slots) {
            if (slot.x() == clicked.x() && slot.y() == clicked.y()) {
                return rank;
            }
            if (same.test(slot)) {
                rank++;
            }
        }
        return rank;
    }

    private static Set<Item> itemsOf(PreviewSlot slot) {
        Set<Item> items = new HashSet<>();
        for (ItemStack stack : slot.items()) {
            items.add(stack.getItem());
        }
        return items;
    }
}
