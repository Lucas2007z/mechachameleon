package nl.mecha_chameleon.mechachameleon;

import nl.mecha_chameleon.mechachameleon.command.MechaChameleonCommands;
import nl.mecha_chameleon.mechachameleon.game.GameManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public final class MechaChameleonMod implements ModInitializer {
    public static final String MOD_ID = "mechachameleon";
    public static final GameManager GAME_MANAGER = new GameManager();

    @Override
    public void onInitialize() {
        MechaChameleonCommands.register(GAME_MANAGER);
        ServerTickEvents.END_SERVER_TICK.register(GAME_MANAGER::tick);
    }
}
