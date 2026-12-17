package it.axonos.core.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;

 
public final class AxonTextArea {

    private AxonTextArea() {
    }

     
    public static MultiLineEditBox create(Font font, int x, int y, int width, int height, Component placeholder) {
        return MultiLineEditBox.builder().setX(x).setY(y).setPlaceholder(placeholder).build(font, width, height, placeholder);
    }
}
