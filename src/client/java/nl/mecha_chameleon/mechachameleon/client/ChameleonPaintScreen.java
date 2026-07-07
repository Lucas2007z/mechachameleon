package nl.mecha_chameleon.mechachameleon.client;

import java.util.Arrays;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class ChameleonPaintScreen extends Screen {
    private static final int LEFT_PANEL = 160;
    private static final int RIGHT_PANEL = 170;
    private static final int CHECK_SIZE = 16;
    private static final List<String> BODY_PARTS = List.of("Head", "Body", "R.Arm", "L.Arm", "R.Leg", "L.Leg");

    private final boolean[] visibleParts = new boolean[] { true, true, true, true, true, true };
    private boolean projectionMode = true;
    private boolean includeBackfaces = true;
    private boolean isolatePaintToFace;
    private int yaw = 99;
    private int brushSize = 14;
    private int softness = 16;
    private int opacity = 88;
    private int selectedRed = 185;
    private int selectedGreen = 75;
    private int selectedBlue = 170;
    private DragTarget dragTarget = DragTarget.NONE;

    public ChameleonPaintScreen(Text title) {
        super(title);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        drawPanels(context);
        drawBodyParts(context);
        drawPoseButtons(context, mouseX, mouseY);
        drawPreviewHints(context);
        drawColorWheel(context);
        drawPaintControls(context);
        drawKeybinds(context);
        drawTooltips(context, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        if (handleBodyPartClick((int) mouseX, (int) mouseY)) {
            return true;
        }
        if (handlePoseClick((int) mouseX, (int) mouseY)) {
            return true;
        }
        if (handleColorWheel((int) mouseX, (int) mouseY)) {
            dragTarget = DragTarget.COLOR;
            return true;
        }
        DragTarget slider = sliderAt((int) mouseX, (int) mouseY);
        if (slider != DragTarget.NONE) {
            dragTarget = slider;
            updateSlider(slider, (int) mouseX);
            return true;
        }
        if (handleToggleClick((int) mouseX, (int) mouseY)) {
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragTarget == DragTarget.COLOR) {
            handleColorWheel((int) mouseX, (int) mouseY);
            return true;
        }
        if (dragTarget != DragTarget.NONE) {
            updateSlider(dragTarget, (int) mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragTarget == DragTarget.COLOR) {
            sendRgb();
        }
        dragTarget = DragTarget.NONE;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_E && (modifiers & GLFW.GLFW_MOD_ALT) != 0) {
            sendRgb();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_A) {
            send("mechachameleon spectate");
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_Q || keyCode == GLFW.GLFW_KEY_E) {
            send("mechachameleon spectate");
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_LEFT_BRACKET) {
            brushSize = Math.max(1, brushSize - 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_BRACKET) {
            brushSize = Math.min(32, brushSize + 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_H) {
            boolean alt = (modifiers & GLFW.GLFW_MOD_ALT) != 0;
            Arrays.fill(visibleParts, alt);
            if (!alt) {
                visibleParts[0] = false;
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_1) {
            send("mechachameleon taunt");
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void drawPanels(DrawContext context) {
        context.fill(0, 0, LEFT_PANEL, height, 0xD010151F);
        context.fill(width - RIGHT_PANEL, 0, width, height, 0xD010151F);
        context.fill(LEFT_PANEL, 0, width - RIGHT_PANEL, height, 0x30000000);

        context.drawTextWithShadow(textRenderer, "Yaw " + yaw + "deg", 20, 42, 0xFFFFFF);
        drawSlider(context, 78, 40, 70, yaw / 180.0F, 0xFF747474, 0xFFFFFFFF);
    }

    private void drawBodyParts(DrawContext context) {
        int x = 22;
        int y = 92;
        for (int i = 0; i < BODY_PARTS.size(); i++) {
            int column = i % 2;
            int row = i / 2;
            int partX = x + column * 72;
            int partY = y + row * 32;
            drawCheckbox(context, partX, partY, visibleParts[i]);
            context.drawTextWithShadow(textRenderer, BODY_PARTS.get(i), partX + 24, partY + 4, 0xFFFFFF);
        }
    }

    private void drawPoseButtons(DrawContext context, int mouseX, int mouseY) {
        int x = 22;
        int y = 242;
        for (int i = 0; i < 8; i++) {
            int column = i % 2;
            int row = i / 2;
            int bx = x + column * 70;
            int by = y + row * 40;
            String label = i == 7 ? "Clear Pose" : "Pose " + (i + 1);
            drawButton(context, bx, by, 66, 28, label, isInside(mouseX, mouseY, bx, by, 66, 28));
        }
    }

    private void drawPreviewHints(DrawContext context) {
        int centerX = (LEFT_PANEL + width - RIGHT_PANEL) / 2;
        int centerY = height / 2 - 12;
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("Player Preview").formatted(Formatting.WHITE), centerX, centerY - 46, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, Text.literal("body parts + paint are controlled here").formatted(Formatting.GRAY), centerX, centerY - 30, 0xAAAAAA);
        context.fill(centerX - 18, centerY - 8, centerX + 18, centerY + 30, 0x553BEA32);
        context.fill(centerX - 12, centerY - 44, centerX + 12, centerY - 8, 0x55F0C2A0);
    }

    private void drawColorWheel(DrawContext context) {
        int centerX = width - RIGHT_PANEL + 86;
        int centerY = 120;
        int radius = 60;
        for (int dy = -radius; dy <= radius; dy += 2) {
            for (int dx = -radius; dx <= radius; dx += 2) {
                double distance = Math.sqrt(dx * dx + dy * dy);
                if (distance > radius) {
                    continue;
                }
                float hue = (float) ((Math.atan2(dy, dx) / (Math.PI * 2.0D)) + 0.5D);
                float saturation = (float) Math.min(1.0D, distance / radius);
                int rgb = hsvToRgb(hue, saturation, 1.0F);
                context.fill(centerX + dx, centerY + dy, centerX + dx + 2, centerY + dy + 2, 0xFF000000 | rgb);
            }
        }
        context.fill(centerX - 2, centerY - 2, centerX + 3, centerY + 3, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, "Color Wheel", width - RIGHT_PANEL + 22, 22, 0xFFFFFF);
    }

    private void drawPaintControls(DrawContext context) {
        int x = width - RIGHT_PANEL + 22;
        int y = 294;
        context.drawTextWithShadow(textRenderer, "Brightness", x, y, 0xFFFFFF);
        drawSlider(context, x, y + 18, 120, brightness(), 0xFF2F2F2F, 0xFFFFFFFF);
        drawEyedropper(context, x, y + 42);
        context.fill(x + 48, y + 40, x + 140, y + 62, 0xFF000000 | selectedRgb());

        int controlY = y + 72;
        context.drawTextWithShadow(textRenderer, "Brush " + brushSize, x, controlY, 0xFFFFFF);
        drawSlider(context, x, controlY + 16, 140, brushSize / 32.0F, 0xFF4A4A4A, 0xFFECECEC);
        context.drawTextWithShadow(textRenderer, "Soft " + softness + "%", x, controlY + 40, 0xFFFFFF);
        drawSlider(context, x, controlY + 56, 140, softness / 100.0F, 0xFF4A4A4A, 0xFFECECEC);
        context.drawTextWithShadow(textRenderer, "Opacity " + opacity + "%", x, controlY + 80, 0xFFFFFF);
        drawSlider(context, x, controlY + 96, 140, opacity / 100.0F, 0xFF4A4A4A, 0xFFECECEC);

        int togglesY = controlY + 128;
        drawCheckbox(context, x, togglesY, projectionMode);
        context.drawTextWithShadow(textRenderer, "Projection mode", x + 24, togglesY + 4, 0xFFFFFF);
        drawCheckbox(context, x, togglesY + 34, includeBackfaces);
        context.drawTextWithShadow(textRenderer, "Include backfaces", x + 24, togglesY + 38, 0xFFFFFF);
        drawCheckbox(context, x, togglesY + 68, isolatePaintToFace);
        context.drawTextWithShadow(textRenderer, "Isolate paint to face", x + 24, togglesY + 72, 0xFFFFFF);
        drawButton(context, x, togglesY + 106, 140, 28, "Reset Skin", false);
    }

    private void drawKeybinds(DrawContext context) {
        int y = height - 160;
        context.drawTextWithShadow(textRenderer, "====== KEYBINDS ======", 20, y, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "A    - toggle spectate", 20, y + 16, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "Q/E  - swap spectate players", 20, y + 32, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "[/]  - change brush size", 20, y + 48, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "H    - hide part", 20, y + 64, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "Alt+H- hide other parts", 20, y + 80, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "E    - toggle eyedropper", 20, y + 96, 0xFFFFFF);
        context.drawTextWithShadow(textRenderer, "1    - taunt", 20, y + 112, 0xFFFFFF);
    }

    private void drawTooltips(DrawContext context, int mouseX, int mouseY) {
        if (isInside(mouseX, mouseY, width - RIGHT_PANEL + 22, 294 + 42, 32, 22)) {
            context.drawTooltip(textRenderer, Text.literal("Eyedropper"), mouseX, mouseY);
        }
    }

    private boolean handleBodyPartClick(int mouseX, int mouseY) {
        int x = 22;
        int y = 92;
        for (int i = 0; i < BODY_PARTS.size(); i++) {
            int column = i % 2;
            int row = i / 2;
            int partX = x + column * 72;
            int partY = y + row * 32;
            if (isInside(mouseX, mouseY, partX, partY, 120, 20)) {
                visibleParts[i] = !visibleParts[i];
                return true;
            }
        }
        return false;
    }

    private boolean handlePoseClick(int mouseX, int mouseY) {
        int x = 22;
        int y = 242;
        for (int i = 0; i < 8; i++) {
            int column = i % 2;
            int row = i / 2;
            int bx = x + column * 70;
            int by = y + row * 40;
            if (isInside(mouseX, mouseY, bx, by, 66, 28)) {
                send(i == 7 ? "mechachameleon clearpose" : "mechachameleon pose " + (i + 1));
                return true;
            }
        }
        return false;
    }

    private boolean handleColorWheel(int mouseX, int mouseY) {
        int centerX = width - RIGHT_PANEL + 86;
        int centerY = 120;
        int dx = mouseX - centerX;
        int dy = mouseY - centerY;
        double distance = Math.sqrt(dx * dx + dy * dy);
        if (distance > 60) {
            return false;
        }
        float hue = (float) ((Math.atan2(dy, dx) / (Math.PI * 2.0D)) + 0.5D);
        float saturation = (float) Math.min(1.0D, distance / 60.0D);
        int rgb = hsvToRgb(hue, saturation, brightness());
        selectedRed = (rgb >> 16) & 255;
        selectedGreen = (rgb >> 8) & 255;
        selectedBlue = rgb & 255;
        return true;
    }

    private boolean handleToggleClick(int mouseX, int mouseY) {
        int x = width - RIGHT_PANEL + 22;
        int togglesY = 294 + 72 + 128;
        if (isInside(mouseX, mouseY, x, togglesY, 150, 22)) {
            projectionMode = !projectionMode;
            return true;
        }
        if (isInside(mouseX, mouseY, x, togglesY + 34, 150, 22)) {
            includeBackfaces = !includeBackfaces;
            return true;
        }
        if (isInside(mouseX, mouseY, x, togglesY + 68, 150, 22)) {
            isolatePaintToFace = !isolatePaintToFace;
            return true;
        }
        if (isInside(mouseX, mouseY, x, togglesY + 106, 140, 28)) {
            selectedRed = 77;
            selectedGreen = 255;
            selectedBlue = 25;
            send("mechachameleon resetskin");
            return true;
        }
        return false;
    }

    private DragTarget sliderAt(int mouseX, int mouseY) {
        int rightX = width - RIGHT_PANEL + 22;
        if (isInside(mouseX, mouseY, 78, 40, 70, 14)) {
            return DragTarget.YAW;
        }
        if (isInside(mouseX, mouseY, rightX, 312, 120, 14)) {
            return DragTarget.BRIGHTNESS;
        }
        if (isInside(mouseX, mouseY, rightX, 382, 140, 14)) {
            return DragTarget.BRUSH;
        }
        if (isInside(mouseX, mouseY, rightX, 422, 140, 14)) {
            return DragTarget.SOFT;
        }
        if (isInside(mouseX, mouseY, rightX, 462, 140, 14)) {
            return DragTarget.OPACITY;
        }
        return DragTarget.NONE;
    }

    private void updateSlider(DragTarget target, int mouseX) {
        int rightX = width - RIGHT_PANEL + 22;
        if (target == DragTarget.YAW) {
            yaw = Math.round(clamp((mouseX - 78) / 70.0F) * 180.0F);
        } else if (target == DragTarget.BRIGHTNESS) {
            float current = brightness();
            float next = clamp((mouseX - rightX) / 120.0F);
            float scale = current == 0.0F ? next : next / current;
            selectedRed = clampColor(Math.round(selectedRed * scale));
            selectedGreen = clampColor(Math.round(selectedGreen * scale));
            selectedBlue = clampColor(Math.round(selectedBlue * scale));
        } else if (target == DragTarget.BRUSH) {
            brushSize = Math.max(1, Math.round(clamp((mouseX - rightX) / 140.0F) * 32.0F));
        } else if (target == DragTarget.SOFT) {
            softness = Math.round(clamp((mouseX - rightX) / 140.0F) * 100.0F);
        } else if (target == DragTarget.OPACITY) {
            opacity = Math.round(clamp((mouseX - rightX) / 140.0F) * 100.0F);
        }
    }

    private void drawCheckbox(DrawContext context, int x, int y, boolean checked) {
        context.fill(x, y, x + CHECK_SIZE, y + CHECK_SIZE, 0xFF343A40);
        if (checked) {
            context.fill(x + 4, y + 4, x + CHECK_SIZE - 4, y + CHECK_SIZE - 4, 0xFF7DDC7A);
        }
    }

    private void drawButton(DrawContext context, int x, int y, int w, int h, String label, boolean hovered) {
        int bg = hovered ? 0xFF8A8A8A : 0xFF6F6F6F;
        context.fill(x, y, x + w, y + h, 0xFF222222);
        context.fill(x + 2, y + 2, x + w - 2, y + h - 2, bg);
        context.drawCenteredTextWithShadow(textRenderer, label, x + w / 2, y + 9, 0xFFFFFF);
    }

    private void drawSlider(DrawContext context, int x, int y, int width, float value, int trackColor, int fillColor) {
        context.fill(x, y, x + width, y + 10, trackColor);
        context.fill(x, y, x + Math.round(width * clamp(value)), y + 10, fillColor);
        int knobX = x + Math.round(width * clamp(value));
        context.fill(knobX - 2, y - 3, knobX + 3, y + 13, 0xFFFFFFFF);
    }

    private void drawEyedropper(DrawContext context, int x, int y) {
        context.fill(x, y, x + 32, y + 22, 0xFF888888);
        context.fill(x + 2, y + 2, x + 30, y + 20, 0xFF2A2A2A);
        context.drawCenteredTextWithShadow(textRenderer, "E", x + 16, y + 7, 0xFFFFFF);
    }

    private void sendRgb() {
        send("mechachameleon color rgb " + selectedRed + " " + selectedGreen + " " + selectedBlue);
    }

    private int selectedRgb() {
        return (selectedRed << 16) | (selectedGreen << 8) | selectedBlue;
    }

    private float brightness() {
        return Math.max(selectedRed, Math.max(selectedGreen, selectedBlue)) / 255.0F;
    }

    private int hsvToRgb(float hue, float saturation, float value) {
        int rgb = java.awt.Color.HSBtoRGB(hue, saturation, value);
        return rgb & 0xFFFFFF;
    }

    private boolean isInside(int mouseX, int mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    private float clamp(float value) {
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    private int clampColor(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private void send(String command) {
        MechaChameleonClient.sendServerCommand(command);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private enum DragTarget {
        NONE,
        COLOR,
        YAW,
        BRIGHTNESS,
        BRUSH,
        SOFT,
        OPACITY
    }
}
