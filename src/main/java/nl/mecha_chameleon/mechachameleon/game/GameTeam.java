package nl.mecha_chameleon.mechachameleon.game;

import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public enum GameTeam {
    HIDER("Hiders", Formatting.GREEN),
    SEEKER("Seekers", Formatting.RED),
    INFECTED("Infected", Formatting.DARK_RED),
    SPECTATOR("Spectators", Formatting.GRAY);

    private final String label;
    private final Formatting color;

    GameTeam(String label, Formatting color) {
        this.label = label;
        this.color = color;
    }

    public String label() {
        return label;
    }

    public Text displayName() {
        return Text.literal(label).formatted(color);
    }
}
