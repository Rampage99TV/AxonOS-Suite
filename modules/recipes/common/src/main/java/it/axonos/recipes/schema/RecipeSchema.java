package it.axonos.recipes.schema;

import com.google.gson.JsonObject;

import java.util.List;

 
public record RecipeSchema(String typeId, String label, String icon, List<SlotSpec> slots, List<ParamSpec> params) {

     
    public JsonObject newRecipeJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", typeId);
        for (SlotSpec slot : slots) {
            if (slot.isList()) {
                json.add(slot.key(), new com.google.gson.JsonArray());
            }
        }
        return json;
    }
}
