package dev.wp.emisemble.compat.sfm;

import ca.teamdman.sfm.client.screen.ManagerScreen;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.widget.Bounds;
import dev.wp.emisemble.Emisemble;
import dev.wp.emisemble.compat.sfm.falling_anvil.FallingAnvilCategory;
import dev.wp.emisemble.compat.sfm.printing_press.PrintingPressCategory;
import net.minecraft.client.gui.components.Button;

/** SFM's two viewer categories; the falling anvil pages are derived from the printing press recipes. */
public final class SfmCompat {
    private SfmCompat() {}

    public static void register(EmiRegistry registry) {
        PrintingPressCategory.register(registry);
        FallingAnvilCategory.register(registry);
        managerButtons(registry);
    }

    private static void managerButtons(EmiRegistry registry) {
        try {
            registry.addExclusionArea(ManagerScreen.class, (screen, add) -> {
                for (Button button : screen.getButtonsForJEIExclusionZones()) {
                    if (button.visible) {
                        add.accept(new Bounds(button.getX(), button.getY(), button.getWidth(), button.getHeight()));
                    }
                }
            });
        } catch (Throwable t) {
            Emisemble.LOGGER.warn("sfm: could not reserve the manager's side buttons", t);
        }
    }
}
