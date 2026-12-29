package it.axonos.unify.client;

import it.axonos.core.network.AxonNetwork;
import it.axonos.unify.client.gui.UnifyScreen;
import it.axonos.unify.model.UnifySettings;
import it.axonos.unify.network.UnifyApplyPayload;
import it.axonos.unify.network.UnifyResultPayload;
import it.axonos.unify.network.UnifySyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public final class AxonUnifyClient {

    private AxonUnifyClient() {
    }

    public static void init() {
        AxonNetwork.setClientHandler(UnifySyncPayload.TYPE, AxonUnifyClient::onSync);
        AxonNetwork.setClientHandler(UnifyResultPayload.TYPE, AxonUnifyClient::onResult);
    }

    public static void apply(UnifySettings draft) {
        Map<String, String> known = ClientUnify.settings().choices;
        List<Map.Entry<String, String>> changes = new ArrayList<>();
        draft.choices.forEach((tag, item) -> {
            if (!item.equals(known.get(tag))) {
                changes.add(Map.entry(tag, item));
            }
        });
        known.keySet().stream().filter(tag -> !draft.choices.containsKey(tag)).forEach(tag -> changes.add(Map.entry(tag, "")));
        int sent = 0;
        do {
            Map<String, String> part = new HashMap<>();
            changes.subList(sent, Math.min(changes.size(), sent + UnifyApplyPayload.MAX_CHANGES)).forEach(entry -> part.put(entry.getKey(), entry.getValue()));
            boolean first = sent == 0;
            sent += UnifyApplyPayload.MAX_CHANGES;
            AxonNetwork.sendToServer(new UnifyApplyPayload(first, sent >= changes.size(), part, draft.hideInViewers, draft.convertInventories));
        } while (sent < changes.size());
    }

    private static void onSync(UnifySyncPayload payload) {
        UnifySettings settings = new UnifySettings();
        settings.choices.putAll(payload.choices());
        settings.hideInViewers = payload.hideInViewers();
        settings.convertInventories = payload.convertInventories();
        ClientUnify.update(payload.groups(), settings);
        Minecraft minecraft = Minecraft.getInstance();
        UnifyScreen.onSettingsChanged(minecraft.gui.screen());
        if (payload.open() != UnifySyncPayload.Open.NO && !(minecraft.gui.screen() instanceof UnifyScreen)) {
            Screen parent = payload.open() == UnifySyncPayload.Open.ON_TOP && !(minecraft.gui.screen() instanceof ChatScreen) ? minecraft.gui.screen() : null;
            minecraft.gui.setScreen(new UnifyScreen(parent, payload.focus()));
        }
    }

    private static void onResult(UnifyResultPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        UnifyScreen.onApplied(minecraft.gui.screen(), payload.success());
        SystemToast.add(minecraft.gui.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
            Component.literal("AxonOS Unify"), Component.literal(payload.message()));
    }
}
