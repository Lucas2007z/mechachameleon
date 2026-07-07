package nl.mecha_chameleon.mechachameleon.game;

import java.util.Arrays;
import java.util.Optional;

import net.minecraft.util.Formatting;

public enum ChameleonColor {
    LIME("lime", 0.30F, 1.00F, 0.10F, Formatting.GREEN),
    PINK("pink", 1.00F, 0.00F, 0.85F, Formatting.LIGHT_PURPLE),
    CYAN("cyan", 0.00F, 0.85F, 1.00F, Formatting.AQUA),
    YELLOW("yellow", 1.00F, 0.95F, 0.00F, Formatting.YELLOW),
    RED("red", 1.00F, 0.10F, 0.10F, Formatting.RED),
    PURPLE("purple", 0.55F, 0.10F, 1.00F, Formatting.DARK_PURPLE),
    WHITE("white", 1.00F, 1.00F, 1.00F, Formatting.WHITE),
    BLACK("black", 0.05F, 0.05F, 0.05F, Formatting.DARK_GRAY);

    private final String id;
    private final float red;
    private final float green;
    private final float blue;
    private final Formatting formatting;

    ChameleonColor(String id, float red, float green, float blue, Formatting formatting) {
        this.id = id;
        this.red = red;
        this.green = green;
        this.blue = blue;
        this.formatting = formatting;
    }

    public String id() {
        return id;
    }

    public float red() {
        return red;
    }

    public float green() {
        return green;
    }

    public float blue() {
        return blue;
    }

    public Formatting formatting() {
        return formatting;
    }

    public static Optional<ChameleonColor> byId(String id) {
        return Arrays.stream(values())
                .filter(color -> color.id.equalsIgnoreCase(id))
                .findFirst();
    }

    public static String ids() {
        return String.join(", ", Arrays.stream(values()).map(ChameleonColor::id).toList());
    }
}
