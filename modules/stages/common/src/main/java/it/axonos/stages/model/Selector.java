package it.axonos.stages.model;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Predicate;


public record Selector(Kind kind, String value, boolean negated) {

    public enum Kind {
        ID,
        TAG,
        MOD,
        OUTPUT,
        TYPE
    }

    public static final String OUTPUT_PREFIX = "output:";
    public static final String TYPE_PREFIX = "type:";

    @Nullable
    public static Selector parse(@Nullable String raw) {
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
            return mod.isEmpty() || !ResourceLocation.isValidNamespace(mod) ? null : new Selector(Kind.MOD, mod, negated);
        }
        Kind kind = Kind.ID;
        if (text.startsWith("#")) {
            kind = Kind.TAG;
            text = text.substring(1);
        } else if (text.startsWith(OUTPUT_PREFIX) && text.indexOf(':', OUTPUT_PREFIX.length()) > 0) {
            kind = Kind.OUTPUT;
            text = text.substring(OUTPUT_PREFIX.length());
        } else if (text.startsWith(TYPE_PREFIX) && text.indexOf(':', TYPE_PREFIX.length()) > 0) {
            kind = Kind.TYPE;
            text = text.substring(TYPE_PREFIX.length());
        }
        ResourceLocation id = text.isEmpty() ? null : ResourceLocation.tryParse(text);
        return id == null ? null : new Selector(kind, id.toString(), negated);
    }

    public boolean isMod(@Nullable String mod) {
        return kind == Kind.MOD && value.equals(mod);
    }

    public boolean matches(ResourceLocation id, Predicate<ResourceLocation> inTag, @Nullable ResourceLocation output) {
        return matches(id, inTag, output, null);
    }

    public boolean matches(ResourceLocation id, Predicate<ResourceLocation> inTag, @Nullable ResourceLocation output,
                           @Nullable ResourceLocation type) {
        return switch (kind) {
            case ID -> id.toString().equals(value);
            case MOD -> id.getNamespace().equals(value);
            case TAG -> inTag.test(ResourceLocation.parse(value));
            case OUTPUT -> output != null && output.toString().equals(value);
            case TYPE -> type != null && type.toString().equals(value);
        };
    }

    @Override
    public String toString() {
        String prefix = switch (kind) {
            case ID -> "";
            case MOD -> "@";
            case TAG -> "#";
            case OUTPUT -> OUTPUT_PREFIX;
            case TYPE -> TYPE_PREFIX;
        };
        return (negated ? "!" : "") + prefix + value;
    }
}
