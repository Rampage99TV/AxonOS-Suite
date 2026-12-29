package it.axonos.check.client;

import it.axonos.check.analysis.Finding;
import it.axonos.check.client.gui.CheckScreen;
import it.axonos.check.network.CheckIgnoredPayload;
import it.axonos.check.network.CheckReportPayload;
import it.axonos.check.network.CheckRequestPayload;
import it.axonos.core.network.AxonNetwork;
import it.axonos.core.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


public final class AxonCheckClient {

    private static final List<Finding> INCOMING = new ArrayList<>();
    private static List<Finding> findings = List.of();
    private static Set<String> ignored = Set.of();
    private static boolean checked;
    private static boolean running;

    private AxonCheckClient() {
    }

    public static void init() {
        AxonNetwork.setClientHandler(CheckReportPayload.TYPE, AxonCheckClient::onReport);
        AxonNetwork.setClientHandler(CheckIgnoredPayload.TYPE, AxonCheckClient::onIgnored);
    }

    public static void clear() {
        findings = List.of();
        ignored = Set.of();
        checked = false;
        running = false;
    }

    public static List<Finding> findings() {
        return findings;
    }

    public static Set<String> ignored() {
        return ignored;
    }

    public static boolean isChecked() {
        return checked;
    }

    public static boolean isRunning() {
        return running;
    }

    public static void run() {
        if (!running) {
            running = true;
            AxonNetwork.sendToServer(new CheckRequestPayload(CheckRequestPayload.Action.RUN, ""));
        }
    }

    public static void setIgnored(String key, boolean ignore) {
        AxonNetwork.sendToServer(new CheckRequestPayload(ignore ? CheckRequestPayload.Action.IGNORE : CheckRequestPayload.Action.RESTORE, key));
    }

    public static boolean hasModule(String module) {
        return Services.PLATFORM.isModLoaded("axonos_" + module);
    }

    public static void openEditor(String module, String action, String target) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.connection.sendCommand("axonos " + module + " " + action + " " + target);
        }
    }

    private static void onReport(CheckReportPayload payload) {
        if (payload.first()) {
            INCOMING.clear();
        }
        INCOMING.addAll(payload.findings());
        if (payload.last()) {
            Set<Item> visible = creativeItems();
            findings = INCOMING.stream().filter(finding -> finding.kind() != Finding.Kind.UNOBTAINABLE || visible.isEmpty()
                || visible.contains(ItemIcons.item(finding.subject()))).toList();
            INCOMING.clear();
            checked = true;
            running = false;
            refresh("");
        }
    }

    private static void onIgnored(CheckIgnoredPayload payload) {
        ignored = Set.copyOf(payload.ignored());
        if (!payload.error().isEmpty()) {
            running = false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (payload.open()) {
            minecraft.gui.setScreen(new CheckScreen());
        } else {
            refresh(payload.error());
        }
    }

    private static void refresh(String error) {
        if (Minecraft.getInstance().gui.screen() instanceof CheckScreen screen) {
            screen.onResults(error);
        }
    }

    private static Set<Item> creativeItems() {
        Minecraft minecraft = Minecraft.getInstance();
        Set<Item> result = new HashSet<>();
        if (minecraft.level == null) {
            return result;
        }
        if (CreativeModeTabs.searchTab().getDisplayItems().isEmpty()) {
            CreativeModeTabs.tryRebuildTabContents(minecraft.level.enabledFeatures(), false, minecraft.level.registryAccess());
        }
        CreativeModeTab operator = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(Identifier.withDefaultNamespace("op_blocks"));
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            if (tab.getType() == CreativeModeTab.Type.CATEGORY && tab != operator) {
                for (ItemStack stack : tab.getDisplayItems()) {
                    result.add(stack.getItem());
                }
            }
        }
        return result;
    }
}
