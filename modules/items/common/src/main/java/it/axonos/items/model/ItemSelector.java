package it.axonos.items.model;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Stream;


public record ItemSelector(Kind kind, String value, boolean negated) {

    public enum Kind {
        ITEM,
        TAG,
        MOD
    }

    @Nullable
    public static ItemSelector parse(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        String text = raw.trim().toLowerCase(Locale.ROOT);
        boolean negated = text.startsWith("!");
        if (negated) {
            text = text.substring(1).trim();
        }
        if (text.startsWith("@")) {
            String mod = text.substring(1);
            return mod.isEmpty() || !ResourceLocation.isValidNamespace(mod) ? null : new ItemSelector(Kind.MOD, mod, negated);
        }
        boolean tag = text.startsWith("#");
        if (tag) {
            text = text.substring(1);
        }
        ResourceLocation id = text.isEmpty() ? null : ResourceLocation.tryParse(text);
        return id == null || id.getPath().isEmpty() ? null : new ItemSelector(tag ? Kind.TAG : Kind.ITEM, id.toString(), negated);
    }

    public static ItemSelector item(ResourceLocation id) {
        return new ItemSelector(Kind.ITEM, id.toString(), false);
    }

    public ItemSelector positive() {
        return negated ? new ItemSelector(kind, value, false) : this;
    }

    public ItemSelector negative() {
        return negated ? this : new ItemSelector(kind, value, true);
    }

    public Stream<ResourceLocation> select(Collection<ResourceLocation> items, Function<ResourceLocation, Collection<ResourceLocation>> tags) {
        return switch (kind) {
            case ITEM -> Stream.of(ResourceLocation.parse(value)).filter(items::contains);
            case TAG -> tags.apply(ResourceLocation.parse(value)).stream();
            case MOD -> items.stream().filter(id -> id.getNamespace().equals(value));
        };
    }

    @Override
    public String toString() {
        String prefix = switch (kind) {
            case ITEM -> "";
            case TAG -> "#";
            case MOD -> "@";
        };
        return (negated ? "!" : "") + prefix + value;
    }
}
