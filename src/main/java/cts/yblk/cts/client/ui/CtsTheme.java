package cts.yblk.cts.client.ui;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Creative-screen themes. Survival chests stay vanilla.
 */
@OnlyIn(Dist.CLIENT)
public record CtsTheme(int panel, int bevelLight, int bevelDark, int inset,
                       int ink, int muted, int buttonText, int button, int buttonHover,
                       int buttonPressed, int buttonDisabled, int rowSelected, int danger, int accent) {
    private static final CtsTheme VANILLA = new CtsTheme(
            0xFFC6C6C6, 0xFFFFFFFF, 0xFF373737, 0xFF8B8B8B,
            0xFF404040, 0xFF555555, 0xFF404040,
            0xFF8B8B8B, 0xFFA0A0A0, 0xFF6E6E6E, 0xFF555555,
            0xFFB4B4B4, 0xFF8B8B8B, 0xFF373737);

    public int slotEdge() {
        return bevelDark;
    }

    public int slotFill() {
        return inset;
    }

    public static CtsTheme current() {
        return VANILLA;
    }
}
