package it.axonos.stages.model;

import com.google.gson.annotations.SerializedName;
import org.jetbrains.annotations.Nullable;


public final class UnlockCondition {

    public enum Type {
        @SerializedName("advancement") ADVANCEMENT(false),
        @SerializedName("item") ITEM(true),
        @SerializedName("craft") CRAFT(true),
        @SerializedName("kill") KILL(true),
        @SerializedName("dimension") DIMENSION(false);

        private final boolean counted;

        Type(boolean counted) {
            this.counted = counted;
        }

        public boolean counted() {
            return counted;
        }

        public boolean live() {
            return this == ADVANCEMENT || this == ITEM || this == DIMENSION;
        }
    }

    @Nullable
    public Type type;
    public String target = "";
    public int count = 1;

    public UnlockCondition() {
    }

    public UnlockCondition(Type type, String target, int count) {
        this.type = type;
        this.target = target;
        this.count = count;
    }

    public int required() {
        return type != null && type.counted() ? Math.max(1, count) : 1;
    }

    public String key() {
        return type + "|" + target;
    }
}
