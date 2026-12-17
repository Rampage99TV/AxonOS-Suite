package it.axonos.keybinds.model;

 
public record KeybindStats(int total, int conflictingKeys, int conflictingBinds, int unassigned, int modified,
                           int dirty) {
}
