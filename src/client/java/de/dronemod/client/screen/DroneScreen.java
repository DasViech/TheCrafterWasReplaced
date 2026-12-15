
package de.dronemod.client.screen;

import de.dronemod.client.TheCrafterWasReplacedClient;
import de.dronemod.inventory.DroneMenu;
import de.dronemod.scripting.ScriptManager;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import java.util.List;

public class DroneScreen extends AbstractContainerScreen<DroneMenu> {

    private static final int SCRIPT_LIST_X = 8;
    private static final int SCRIPT_LIST_Y = 26;
    private static final int SCRIPT_WIDTH = 48;
    private static final int SCRIPT_HEIGHT = 14;

    private static final int CONTROLS_X = 120;
    private static final int CONTROLS_Y = 30;
    private static final int BUTTON_WIDTH = 48;
    private static final int BUTTON_HEIGHT = 16;

    private static final int COLOR_BACKGROUND = 0xFFC6C6C6;
    private static final int COLOR_BORDER = 0xFF555555;
    private static final int COLOR_BUTTON = 0xFFAAAAAA;
    private static final int COLOR_BUTTON_DISABLED = 0xFF777777;
    private static final int COLOR_SELECTED = 0xFF7777AA;
    private static final int COLOR_TEXT = 0xFF404040;

    private final ScriptManager scriptManager =
            TheCrafterWasReplacedClient.getScriptManager();

    private List<String> availableScripts;
    private String selectedScript;
    private int scrollOffset;
    private static final int VISIBLE_SCRIPTS = 3;

    public DroneScreen(
            DroneMenu menu,
            Inventory playerInventory,
            Component title
    ) {
        super(menu, playerInventory, title);

        this.availableScripts = scriptManager.getAvailableScripts();
    }

    @Override
    public void extractBackground(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        int x = this.leftPos;
        int y = this.topPos;

        drawMainBackground(graphics, x, y);
        drawSlotBackgrounds(graphics);

        drawScriptList(graphics, x, y);
        drawControls(graphics, x, y);
    }

    private void drawSlotBackgrounds(GuiGraphicsExtractor graphics) {
        // Drone inventory: 3x3
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                drawSlotBackground(
                        graphics,
                        (this.leftPos + 62 + col * 18) - 1,
                        (this.topPos + 17 + row * 18) - 1
                );
            }
        }

        // Player inventory: 3x3
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                drawSlotBackground(
                        graphics,
                        (this.leftPos + 8 + col * 18) - 1,
                        (this.topPos + 84 + row * 18) - 1
                );
            }
        }

        // Hotbar
        for (int col = 0; col < 9; col++) {
            drawSlotBackground(
                    graphics,
                    (this.leftPos + 8 + col * 18) - 1,
                    (this.topPos + 142) - 1
            );
        }
    }

    private void drawSlotBackground(
            GuiGraphicsExtractor graphics,
            int x,
            int y
    ) {
        // upper dark edge
        graphics.fill(x, y, x + 18, y + 1, 0xFF555555);

        // left dark edge
        graphics.fill(x, y, x + 1, y + 18, 0xFF555555);

        // bright lower edge
        graphics.fill(x, y + 17, x + 18, y + 18, 0xFFFFFFFF);

        // bright right edge
        graphics.fill(x + 17, y, x + 18, y + 18, 0xFFFFFFFF);

        // slot area
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }

    @Override
    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double horizontalAmount,
            double verticalAmount
    ) {
        int listX = this.leftPos + SCRIPT_LIST_X;
        int listY = this.topPos + SCRIPT_LIST_Y;

        int listWidth = SCRIPT_WIDTH;
        int listHeight = VISIBLE_SCRIPTS * SCRIPT_HEIGHT;

        boolean mouseOverList =
                mouseX >= listX &&
                        mouseX <= listX + listWidth &&
                        mouseY >= listY &&
                        mouseY <= listY + listHeight;

        if (!mouseOverList) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }

        int maxOffset = Math.max(0, availableScripts.size() - VISIBLE_SCRIPTS);

        if (verticalAmount < 0) {
            scrollOffset = Math.min(scrollOffset + 1, maxOffset);
        } else if (verticalAmount > 0) {
            scrollOffset = Math.max(scrollOffset - 1, 0);
        }

        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (button == 1) {
            int listX = this.leftPos + SCRIPT_LIST_X;
            int listY = this.topPos + SCRIPT_LIST_Y;

            for (int i = 0; i < VISIBLE_SCRIPTS; i++) {
                int scriptIndex = i + scrollOffset;

                if (scriptIndex >= availableScripts.size()) {
                    break;
                }

                int entryY = listY + i * SCRIPT_HEIGHT;

                boolean mouseOverEntry =
                        mouseX >= listX &&
                                mouseX <= listX + SCRIPT_WIDTH &&
                                mouseY >= entryY &&
                                mouseY <= entryY + SCRIPT_HEIGHT - 1;

                if (mouseOverEntry) {
                    selectedScript = availableScripts.get(scriptIndex);
                    return true;
                }
            }

            // Start button
            int buttonX = this.leftPos + CONTROLS_X;
            int buttonY = this.topPos + CONTROLS_Y;

            boolean mouseOverStart =
                    mouseX >= buttonX &&
                            mouseX <= buttonX + BUTTON_WIDTH &&
                            mouseY >= buttonY &&
                            mouseY <= buttonY + BUTTON_HEIGHT;

            if (mouseOverStart && selectedScript != null) {
                startSelectedScript();
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    private void startSelectedScript() {
        try {
            String source = scriptManager.loadScript(selectedScript);

            if (menu.getDrone() == null) {
                return;
            }

            TheCrafterWasReplacedClient.sendDroneScript(
                    menu.getDrone(),
                    source
            );

            this.onClose();

        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    private void drawMainBackground(
            GuiGraphicsExtractor graphics,
            int x,
            int y
    ) {
        graphics.fill(
                x, y,
                x + this.imageWidth,
                y + this.imageHeight,
                COLOR_BACKGROUND
        );

        graphics.fill(x, y, x + this.imageWidth, y + 2, COLOR_BORDER);
        graphics.fill(x, y, x + 2, y + this.imageHeight, COLOR_BORDER);
        graphics.fill(
                x + this.imageWidth - 2,
                y,
                x + this.imageWidth,
                y + this.imageHeight,
                COLOR_BORDER
        );
        graphics.fill(
                x,
                y + this.imageHeight - 2,
                x + this.imageWidth,
                y + this.imageHeight,
                COLOR_BORDER
        );
    }

    private void drawScriptList(
            GuiGraphicsExtractor graphics,
            int x,
            int y
    ) {
        int listX = x + SCRIPT_LIST_X;
        int listY = y + SCRIPT_LIST_Y;

        graphics.text(
                this.font,
                Component.translatable("gui.drone-mod.scripts"),
                listX,
                y + 17,
                COLOR_TEXT,
                false
        );

        for (int i = 0; i < VISIBLE_SCRIPTS; i++) {
            int scriptIndex = i + scrollOffset;

            if (scriptIndex >= availableScripts.size()) {
                break;
            }

            int scriptX = listX;
            int scriptY = listY + i * SCRIPT_HEIGHT;

            String scriptName = availableScripts.get(scriptIndex);

            int backgroundColor = scriptName.equals(selectedScript)
                    ? COLOR_SELECTED
                    : COLOR_BUTTON;

            graphics.fill(
                    scriptX,
                    scriptY,
                    scriptX + SCRIPT_WIDTH,
                    scriptY + 13,
                    COLOR_BORDER
            );

            graphics.fill(
                    scriptX + 1,
                    scriptY + 1,
                    scriptX + SCRIPT_WIDTH - 1,
                    scriptY + 12,
                    backgroundColor
            );

            graphics.text(
                    this.font,
                    scriptName,
                    scriptX + 3,
                    scriptY + 3,
                    COLOR_TEXT,
                    false
            );
        }
    }

    private void drawControls(
            GuiGraphicsExtractor graphics,
            int x,
            int y
    ) {
        graphics.text(
                this.font,
                Component.translatable("gui.drone-mod.controls"),
                x + CONTROLS_X,
                y + 17,
                COLOR_TEXT,
                false
        );

        int buttonX = x + CONTROLS_X;
        int buttonY = y + CONTROLS_Y;

        boolean enabled = selectedScript != null;

        int buttonColor = enabled
                ? COLOR_BUTTON
                : COLOR_BUTTON_DISABLED;

        graphics.fill(
                buttonX,
                buttonY,
                buttonX + BUTTON_WIDTH,
                buttonY + BUTTON_HEIGHT,
                COLOR_BORDER
        );

        graphics.fill(
                buttonX + 1,
                buttonY + 1,
                buttonX + BUTTON_WIDTH - 1,
                buttonY + BUTTON_HEIGHT - 1,
                buttonColor
        );

        graphics.text(
                this.font,
                Component.translatable("gui.drone-mod.start"),
                buttonX + 6,
                buttonY + 4,
                enabled ? COLOR_TEXT : 0xFF999999,
                false
        );
    }

}
