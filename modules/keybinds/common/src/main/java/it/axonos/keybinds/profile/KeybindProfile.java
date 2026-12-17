package it.axonos.keybinds.profile;

import java.util.LinkedHashMap;
import java.util.Map;

 
public final class KeybindProfile {

    public static final int SCHEMA_VERSION = 1;

    public int schemaVersion = SCHEMA_VERSION;
    public String profileName = "Modpack Default";
    public String profileVersion = "1.0.0";
    public boolean reapplyOnVersionBump = false;
    public Map<String, String> bindings = new LinkedHashMap<>();

    public KeybindProfile() {
    }

    public KeybindProfile(String profileName, String profileVersion, boolean reapplyOnVersionBump,
                          Map<String, String> bindings) {
        this.profileName = profileName;
        this.profileVersion = profileVersion;
        this.reapplyOnVersionBump = reapplyOnVersionBump;
        this.bindings = new LinkedHashMap<>(bindings);
    }

     
    public Map<String, String> bindings() {
        return bindings == null ? Map.of() : bindings;
    }

     
    public String version() {
        return profileVersion == null ? "" : profileVersion;
    }
}
