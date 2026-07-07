package nl.mecha_chameleon.mechachameleon.client;

import org.lwjgl.glfw.GLFW;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

public final class MechaChameleonClient implements ClientModInitializer {
    private static KeyBinding openPainterKey;

    @Override
    public void onInitializeClient() {
        openPainterKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.mechachameleon.open_painter",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_K,
                "category.mechachameleon"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openPainterKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new ChameleonPaintScreen(Text.literal("MechaChameleon Painter")));
                }
            }
        });
    }

    static void sendServerCommand(String command) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null && client.player.networkHandler != null) {
            client.player.networkHandler.sendChatCommand(command);
        }
    }
}
