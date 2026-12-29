package it.axonos.core.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;


public class AxonTextArea extends MultiLineEditBox {

    public AxonTextArea(Font font, int x, int y, int width, int height, Component placeholder) {
        super(font, x, y, width, height, placeholder, placeholder);
    }
}
