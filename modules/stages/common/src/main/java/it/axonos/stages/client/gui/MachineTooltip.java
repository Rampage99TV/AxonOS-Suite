package it.axonos.stages.client.gui;

import it.axonos.core.client.gui.AxonDrawHelper;
import it.axonos.core.client.gui.AxonTheme;
import it.axonos.stages.client.Machines;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;


final class MachineTooltip {

    private static final int ICON = 16;
    private static final int STEP = 18;
    private static final int TEXT = 12;
    private static final int PER_LINE = 9;
    private static final int MARGIN = 6;

    private record Line(String text, int color, List<ItemStack> icons) {

        int height() {
            return icons.isEmpty() ? TEXT : STEP;
        }

        int width(Font font) {
            return icons.size() * STEP + font.width(text);
        }
    }

    private MachineTooltip() {
    }

    static List<ItemStack> icons(List<Machines.Process> processes) {
        if (processes.size() == 1) {
            return processes.get(0).machines();
        }
        List<ItemStack> icons = new ArrayList<>();
        for (Machines.Process process : processes) {
            process.machines().stream().findFirst().filter(first -> icons.stream().noneMatch(icon -> icon.is(first.getItem())))
                .ifPresent(icons::add);
        }
        return icons;
    }

    static String title(Machines.Process process) {
        String name = StageCandidates.title(process.type().getPath());
        String mod = process.type().getNamespace();
        return mod.equals("minecraft") ? name : name + ", " + StageCandidates.modName(mod);
    }

    private static List<Line> lines(List<Machines.Process> processes) {
        List<Line> lines = new ArrayList<>();
        for (Machines.Process process : processes) {
            boolean only = processes.size() == 1;
            lines.add(new Line(title(process) + (only ? "" : " (" + process.recipes() + ")"), AxonTheme.TEXT_PRIMARY, List.of()));
            List<ItemStack> machines = process.machines();
            if (only) {
                machines.forEach(machine -> lines.add(new Line(machine.getHoverName().getString(), AxonTheme.TEXT_SECONDARY, List.of(machine))));
            } else {
                for (int i = 0; i < machines.size(); i += PER_LINE) {
                    lines.add(new Line("", AxonTheme.TEXT_SECONDARY, machines.subList(i, Math.min(machines.size(), i + PER_LINE))));
                }
            }
            if (machines.isEmpty()) {
                lines.add(new Line("Machine not known", AxonTheme.TEXT_SECONDARY, List.of()));
            }
        }
        return lines;
    }

    private static List<Line> fit(List<Line> lines, int available) {
        int used = 0;
        for (Line line : lines) {
            used += line.height();
        }
        if (used <= available) {
            return lines;
        }
        List<Line> shown = new ArrayList<>();
        int left = available - TEXT;
        for (Line line : lines) {
            left -= line.height();
            if (left < 0) {
                break;
            }
            shown.add(line);
        }
        int hidden = lines.subList(shown.size(), lines.size()).stream().mapToInt(line -> line.icons().size()).sum();
        shown.add(new Line("and " + hidden + " more", AxonTheme.TEXT_SECONDARY, List.of()));
        return shown;
    }

    static void draw(GuiGraphics graphics, Font font, List<Machines.Process> processes, int mouseX, int mouseY, int screenWidth, int screenHeight) {
        List<Line> lines = fit(lines(processes), screenHeight - 4 * MARGIN);
        int w = 0;
        int h = 0;
        for (Line line : lines) {
            w = Math.max(w, line.width(font));
            h += line.height();
        }
        int x = Math.max(MARGIN, Math.min(mouseX - w / 2, screenWidth - MARGIN - w));
        int y = Math.max(MARGIN, Math.min(mouseY + 3 * MARGIN, screenHeight - MARGIN - h));
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        TooltipRenderUtil.renderTooltipBackground(graphics, x, y, w, h, 0);
        for (Line line : lines) {
            int left = x;
            for (ItemStack icon : line.icons()) {
                AxonDrawHelper.drawItem(graphics, icon, left, y + (STEP - ICON) / 2);
                left += STEP;
            }
            AxonDrawHelper.drawText(graphics, font, line.text(), left, y + (line.height() - AxonTheme.FONT_HEIGHT) / 2, line.color());
            y += line.height();
        }
        graphics.pose().popPose();
    }
}
