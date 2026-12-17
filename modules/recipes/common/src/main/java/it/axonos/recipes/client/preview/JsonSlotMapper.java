package it.axonos.recipes.client.preview;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import com.google.gson.JsonPrimitive;
import it.axonos.core.util.AxonRegistryHelper;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

 
public final class JsonSlotMapper {

     
    public enum Kind { ITEM, FLUID, OTHER }

     
    public interface Edit {
         
        boolean set(Kind kind, String id);

         
        boolean remove();

         
        void scroll(int dir, boolean fast, boolean chance);

         
        boolean accepts(Kind kind);

         
        @Nullable
        default JsonObject value() {
            return null;
        }
    }

    private static final String KEY_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789abcdefghijklmnopqrstuvwxyz";

    private final JsonObject root;
    private final List<Node> nodes = new ArrayList<>();
    @Nullable
    private Grid grid;

    private JsonSlotMapper(JsonObject root) {
        this.root = root;
        walk(root, null, -1, null, false);
    }

     
    @Nullable
    public static Edit map(RecipePreview preview, PreviewSlot clicked, JsonObject root) {
        return new JsonSlotMapper(root).find(preview, clicked);
    }

     

     
    private static final class Node {
        JsonObject obj;
        @Nullable
        JsonArray parentArray;
        Kind kind;
        boolean output;
        String idKey;
        @Nullable
        String countKey;
        Set<String> ids = new HashSet<>();
    }

    private static boolean isOutputKey(@Nullable String key) {
        if (key == null) {
            return false;
        }
        String k = key.toLowerCase(Locale.ROOT);
        return k.contains("result") || k.contains("output");
    }

    private void walk(JsonElement element, @Nullable String key, int index, @Nullable JsonArray parentArray, boolean output) {
        boolean out = output || isOutputKey(key);
        if (element.isJsonArray()) {
            JsonArray array = element.getAsJsonArray();
            for (int i = 0; i < array.size(); i++) {
                walk(array.get(i), key, i, array, out);
            }
            return;
        }
        if (!element.isJsonObject()) {
            return;
        }
        JsonObject obj = element.getAsJsonObject();
        Node node = classify(obj);
        if (node != null) {
            node.output = out;
            node.parentArray = parentArray;
            nodes.add(node);
            return;
        }
        boolean shaped = obj.has("pattern") && obj.get("pattern").isJsonArray() && obj.has("key") && obj.get("key").isJsonObject();
        if (shaped && grid == null) {
            grid = new Grid(obj);
        }
        for (Map.Entry<String, JsonElement> member : obj.entrySet()) {
            if (shaped && (member.getKey().equals("key") || member.getKey().equals("pattern"))) {
                continue;
            }
            walk(member.getValue(), member.getKey(), -1, null, out);
        }
    }

    @Nullable
    private static String string(JsonObject obj, String key) {
        JsonElement e = obj.get(key);
        return e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isString() ? e.getAsString() : null;
    }

    @Nullable
    private static Node classify(JsonObject obj) {
        Node node = new Node();
        node.obj = obj;
        String value;
        if ((value = string(obj, "item")) != null) {
            node.kind = Kind.ITEM;
            node.idKey = "item";
            node.ids.add(value);
            node.countKey = obj.has("count") ? "count" : null;
        } else if ((value = string(obj, "fluid")) != null) {
            node.kind = Kind.FLUID;
            node.idKey = "fluid";
            node.ids.add(value);
            node.countKey = obj.has("amount") ? "amount" : null;
        } else if ((value = string(obj, "tag")) != null) {
            Identifier tag = AxonRegistryHelper.parseId(value);
            if (tag == null) {
                return null;
            }
            node.idKey = "tag";
            if (obj.has("amount")) {
                node.countKey = "amount";
                AxonRegistryHelper.fluidTagContents(tag).forEach(f -> node.ids.add(AxonRegistryHelper.fluidId(f).toString()));
                if (node.ids.isEmpty()) {
                     
                    node.kind = Kind.OTHER;
                    node.ids.addAll(otherTagContents(tag));
                } else {
                    node.kind = Kind.FLUID;
                }
            } else {
                node.kind = Kind.ITEM;
                node.countKey = obj.has("count") ? "count" : null;
                AxonRegistryHelper.tagItems(AxonRegistryHelper.itemTag(tag)).forEach(i -> node.ids.add(AxonRegistryHelper.itemId(i).toString()));
            }
        } else if ((value = firstString(obj, "chemical", "gas", "infuse_type", "pigment", "slurry")) != null) {
            node.kind = Kind.OTHER;
            node.idKey = obj.has("chemical") ? "chemical" : obj.has("gas") ? "gas" : obj.has("infuse_type") ? "infuse_type"
                : obj.has("pigment") ? "pigment" : "slurry";
            node.ids.add(value);
            node.countKey = obj.has("amount") ? "amount" : null;
        } else if ((value = string(obj, "id")) != null) {
            if (obj.has("amount") && AxonRegistryHelper.fluid(value).isPresent()) {
                node.kind = Kind.FLUID;
                node.countKey = "amount";
            } else if (AxonRegistryHelper.item(value).isPresent()) {
                node.kind = Kind.ITEM;
                node.countKey = "count";
            } else if (obj.has("amount")) {
                node.kind = Kind.OTHER;
                node.countKey = "amount";
            } else {
                return null;
            }
            node.idKey = "id";
            node.ids.add(value);
        } else {
            return null;
        }
        return node;
    }

     
    private static Set<String> otherTagContents(Identifier tag) {
        Set<String> ids = new LinkedHashSet<>();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return ids;
        }
        try {
            minecraft.level.registryAccess().registries().forEach(entry -> addTagIds(entry.value(), tag, ids));
        } catch (RuntimeException ignored) {
             
        }
        return ids;
    }

    private static <T> void addTagIds(Registry<T> registry, Identifier tag, Set<String> ids) {
        if (registry.key().equals(Registries.ITEM) || registry.key().equals(Registries.FLUID)) {
            return;
        }
        registry.get(TagKey.create(registry.key(), tag)).ifPresent(set -> set.forEach(holder ->
            holder.unwrapKey().ifPresent(key -> ids.add(key.identifier().toString()))));
    }

    @Nullable
    private static String firstString(JsonObject obj, String... keys) {
        for (String key : keys) {
            String value = string(obj, key);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

     

    private static Set<String> shown(PreviewSlot slot, Kind kind) {
        Set<String> ids = new LinkedHashSet<>();
        switch (kind) {
            case ITEM -> slot.items().forEach(s -> ids.add(AxonRegistryHelper.itemId(s.getItem()).toString()));
            case FLUID -> ids.addAll(slot.fluids());
            case OTHER -> ids.addAll(slot.others());
        }
        return ids;
    }

    private static Kind kindOf(PreviewSlot slot) {
        return !slot.items().isEmpty() ? Kind.ITEM : !slot.fluids().isEmpty() ? Kind.FLUID : Kind.OTHER;
    }

    @Nullable
    private Edit find(RecipePreview preview, PreviewSlot clicked) {
        List<PreviewSlot> slots = preview.slots();
        if (grid != null && !clicked.output()) {
            Edit cell = grid.cellEdit(slots, clicked);
            if (cell != null) {
                return cell;
            }
        }
        if (clicked.isEmpty()) {
            return addEdit(clicked.output());
        }
        Kind kind = kindOf(clicked);
        Set<String> ids = shown(clicked, kind);
        List<PreviewSlot> sameRole = slots.stream().filter(s -> s.output() == clicked.output() && !s.isEmpty()).toList();
        Node node = best(kind, ids, n -> n.output == clicked.output(), sameRole, clicked);
        if (node == null) {
             
            node = best(kind, ids, n -> true, slots.stream().filter(s -> !s.isEmpty()).toList(), clicked);
        }
        return node != null ? new NodeEdit(node) : null;
    }

    @Nullable
    private Node best(Kind kind, Set<String> ids, Predicate<Node> role, List<PreviewSlot> peers, PreviewSlot clicked) {
        List<Node> candidates = nodes.stream().filter(n -> n.kind == kind && role.test(n) && n.ids.equals(ids)).toList();
        if (candidates.isEmpty()) {
            candidates = nodes.stream().filter(n -> n.kind == kind && role.test(n) && n.ids.stream().anyMatch(ids::contains)).toList();
        }
        if (candidates.isEmpty()) {
             
            List<Node> sameKind = nodes.stream().filter(n -> n.kind == kind && role.test(n)).toList();
            if (sameKind.isEmpty()) {
                return null;
            }
            int rank = 0;
            for (PreviewSlot peer : peers) {
                if (peer.x() == clicked.x() && peer.y() == clicked.y()) {
                    break;
                }
                if (kindOf(peer) == kind) {
                    rank++;
                }
            }
            return sameKind.get(Math.min(rank, sameKind.size() - 1));
        }
        int rank = 0;
        for (PreviewSlot peer : peers) {
            if (peer.x() == clicked.x() && peer.y() == clicked.y()) {
                break;
            }
            if (kindOf(peer) == kind && shown(peer, kind).equals(ids)) {
                rank++;
            }
        }
        return candidates.get(Math.min(rank, candidates.size() - 1));
    }

     
    @Nullable
    private Edit addEdit(boolean output) {
        for (Node node : nodes) {
            if (node.output == output && node.parentArray != null) {
                JsonArray array = node.parentArray;
                return new AddEdit(array, output);
            }
        }
        return null;
    }

     

    private static JsonObject newValue(Kind kind, String id, boolean output) {
        JsonObject obj = new JsonObject();
        switch (kind) {
            case ITEM -> {
                obj.addProperty(output ? "id" : "item", id);
                if (output) {
                    obj.addProperty("count", 1);
                }
            }
            case FLUID -> {
                obj.addProperty(output ? "id" : "fluid", id);
                obj.addProperty("amount", 1000);
            }
            case OTHER -> {
                obj.addProperty(output ? "id" : "chemical", id);
                obj.addProperty("amount", 1000);
            }
        }
        return obj;
    }

    private record NodeEdit(Node node) implements Edit {
        @Override
        public JsonObject value() {
            return node.obj;
        }

        @Override
        public boolean accepts(Kind kind) {
            return kind == node.kind;
        }

        @Override
        public boolean set(Kind kind, String id) {
            if (kind != node.kind) {
                return false;
            }
            JsonObject obj = node.obj;
            if (node.idKey.equals("tag")) {
                obj.remove("tag");
                obj.addProperty(kind == Kind.FLUID ? "fluid" : kind == Kind.ITEM ? "item" : "chemical", id);
            } else {
                obj.addProperty(node.idKey, id);
            }
            return true;
        }

        @Override
        public boolean remove() {
            if (node.parentArray == null) {
                return false;
            }
            node.parentArray.remove(node.obj);
            return true;
        }

        @Override
        public void scroll(int dir, boolean fast, boolean chance) {
            JsonObject obj = node.obj;
            if (chance && obj.has("chance") && obj.get("chance").isJsonPrimitive()) {
                float value = obj.get("chance").getAsFloat() + dir * 0.05F;
                obj.addProperty("chance", Math.round(Math.max(0.01F, Math.min(1F, value)) * 100F) / 100F);
                return;
            }
            String key = node.countKey;
            if (key == null) {
                if (!node.output || node.kind != Kind.ITEM) {
                    return;
                }
                key = "count";
            }
            int current = obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsInt() : 1;
            int step = node.kind == Kind.ITEM ? (fast ? 8 : 1) : (fast ? 500 : 50);
            obj.addProperty(key, Math.max(1, Math.min(node.kind == Kind.ITEM ? 999 : 1_000_000, current + dir * step)));
            node.countKey = key;
        }
    }

    private record AddEdit(JsonArray array, boolean output) implements Edit {
        @Override
        public boolean accepts(Kind kind) {
            return true;
        }

        @Override
        public boolean set(Kind kind, String id) {
            array.add(newValue(kind, id, output));
            return true;
        }

        @Override
        public boolean remove() {
            return false;
        }

        @Override
        public void scroll(int dir, boolean fast, boolean chance) {
        }
    }

     
    private static final class Grid {
        private final JsonObject recipe;

        Grid(JsonObject recipe) {
            this.recipe = recipe;
        }

        private List<String> rows() {
            List<String> rows = new ArrayList<>();
            for (JsonElement e : recipe.getAsJsonArray("pattern")) {
                rows.add(e.getAsString());
            }
            return rows;
        }

        private JsonObject key() {
            return recipe.getAsJsonObject("key");
        }

         
        @Nullable
        Edit cellEdit(List<PreviewSlot> slots, PreviewSlot clicked) {
            List<PreviewSlot> inputs = slots.stream().filter(s -> !s.output()).toList();
            int minX = inputs.stream().mapToInt(PreviewSlot::x).min().orElse(clicked.x());
            int minY = inputs.stream().mapToInt(PreviewSlot::y).min().orElse(clicked.y());
            int cellW = cellSize(inputs.stream().map(PreviewSlot::x).distinct().sorted().toList(), clicked.w());
            int cellH = cellSize(inputs.stream().map(PreviewSlot::y).distinct().sorted().toList(), clicked.h());
            int cols = (int) inputs.stream().map(PreviewSlot::x).distinct().count();
            int rowsCount = (int) inputs.stream().map(PreviewSlot::y).distinct().count();
            int col = Math.round((clicked.x() - minX) / (float) cellW);
            int row = Math.round((clicked.y() - minY) / (float) cellH);
            if (col < 0 || row < 0 || col >= Math.max(cols, 1) || row >= Math.max(rowsCount, 1)) {
                return null;
            }
            return new CellEdit(this, row, col);
        }

        private static int cellSize(List<Integer> positions, int fallback) {
            int best = Integer.MAX_VALUE;
            for (int i = 1; i < positions.size(); i++) {
                best = Math.min(best, positions.get(i) - positions.get(i - 1));
            }
            return best == Integer.MAX_VALUE || best <= 0 ? Math.max(1, fallback) : best;
        }

        void setCell(int row, int col, char symbol) {
            List<String> rows = rows();
            int width = Math.max(col + 1, rows.stream().mapToInt(String::length).max().orElse(0));
            while (rows.size() <= row) {
                rows.add("");
            }
            JsonArray pattern = new JsonArray();
            for (int r = 0; r < rows.size(); r++) {
                StringBuilder line = new StringBuilder(rows.get(r));
                while (line.length() < width) {
                    line.append(' ');
                }
                if (r == row) {
                    line.setCharAt(col, symbol);
                }
                pattern.add(new JsonPrimitive(line.toString()));
            }
            recipe.add("pattern", trim(pattern));
            dropUnusedKeys();
        }

         
        private static JsonArray trim(JsonArray pattern) {
            List<String> rows = new ArrayList<>();
            pattern.forEach(e -> rows.add(e.getAsString()));
            while (!rows.isEmpty() && rows.get(rows.size() - 1).isBlank() && rows.size() > 1) {
                rows.remove(rows.size() - 1);
            }
            int width = 0;
            for (String row : rows) {
                width = Math.max(width, row.stripTrailing().length());
            }
            JsonArray out = new JsonArray();
            for (String row : rows) {
                StringBuilder line = new StringBuilder(row.length() > width ? row.substring(0, width) : row);
                while (line.length() < width) {
                    line.append(' ');
                }
                out.add(new JsonPrimitive(line.toString()));
            }
            return out;
        }

        private void dropUnusedKeys() {
            Set<Character> used = new HashSet<>();
            rows().forEach(row -> row.chars().forEach(c -> used.add((char) c)));
            List<String> unused = key().keySet().stream().filter(k -> k.length() != 1 || !used.contains(k.charAt(0))).toList();
            unused.forEach(k -> key().remove(k));
        }

        char symbolFor(Kind kind, String id) {
            for (Map.Entry<String, JsonElement> entry : key().entrySet()) {
                JsonElement value = entry.getValue();
                if (entry.getKey().length() == 1 && value.isJsonObject() && id.equals(string(value.getAsJsonObject(), "item"))
                    && value.getAsJsonObject().size() == 1) {
                    return entry.getKey().charAt(0);
                }
            }
            for (char c : KEY_CHARS.toCharArray()) {
                if (!key().has(String.valueOf(c))) {
                    JsonObject value = new JsonObject();
                    value.addProperty("item", id);
                    key().add(String.valueOf(c), value);
                    return c;
                }
            }
            return ' ';
        }
    }

    private record CellEdit(Grid grid, int row, int col) implements Edit {
         
        @Override
        public JsonObject value() {
            List<String> rows = grid.rows();
            if (row >= rows.size() || col >= rows.get(row).length()) {
                return null;
            }
            JsonElement entry = grid.key().get(String.valueOf(rows.get(row).charAt(col)));
            return entry != null && entry.isJsonObject() ? entry.getAsJsonObject() : null;
        }

        @Override
        public boolean accepts(Kind kind) {
            return kind == Kind.ITEM;
        }

        @Override
        public boolean set(Kind kind, String id) {
            if (kind != Kind.ITEM) {
                return false;
            }
            char symbol = grid.symbolFor(kind, id);
            if (symbol == ' ') {
                return false;
            }
            grid.setCell(row, col, symbol);
            return true;
        }

        @Override
        public boolean remove() {
            grid.setCell(row, col, ' ');
            return true;
        }

        @Override
        public void scroll(int dir, boolean fast, boolean chance) {
        }
    }
}
