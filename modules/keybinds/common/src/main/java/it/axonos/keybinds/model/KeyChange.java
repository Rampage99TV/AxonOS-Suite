package it.axonos.keybinds.model;

import com.mojang.blaze3d.platform.InputConstants;

 
public record KeyChange(KeybindEntry entry, InputConstants.Key from, InputConstants.Key to) {
}
