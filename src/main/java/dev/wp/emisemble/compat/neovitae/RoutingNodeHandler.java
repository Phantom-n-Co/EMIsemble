package dev.wp.emisemble.compat.neovitae;

import com.breakinblocks.neovitae.client.screen.RoutingNodeScreen;
import com.breakinblocks.neovitae.common.blockentity.routing.InputRoutingNodeBlockEntity;
import com.breakinblocks.neovitae.common.menu.RoutingNodeMenu;
import dev.emi.emi.api.EmiDragDropHandler;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiIngredient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;

import java.util.List;

public final class RoutingNodeHandler
        implements EmiRecipeHandler<RoutingNodeMenu>, EmiDragDropHandler<RoutingNodeScreen> {

    private static final int HIGHLIGHT = 0x8822BB33;

    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<RoutingNodeMenu> screen) {
        return new EmiPlayerInventory(List.of());
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        return !recipe.getInputs().isEmpty() || !recipe.getOutputs().isEmpty();
    }

    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<RoutingNodeMenu> context) {
        return context.getType() == EmiCraftContext.Type.FILL_BUTTON
                && context.getScreenHandler().tile != null
                && !NeoVitaeCompat.collect(source(context.getScreenHandler(), recipe)).isEmpty();
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<RoutingNodeMenu> context) {
        RoutingNodeMenu menu = context.getScreenHandler();
        NeoVitaeCompat.add(menu, NeoVitaeCompat.collect(source(menu, recipe)));
        return true;
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(EmiRecipe recipe, EmiCraftContext<RoutingNodeMenu> context) {
        String key;
        if (!canCraft(recipe, context)) {
            key = "emisemble.routing_node.fill_none";
        } else if (context.getScreenHandler().tile instanceof InputRoutingNodeBlockEntity) {
            key = "emisemble.routing_node.fill_outputs";
        } else {
            key = "emisemble.routing_node.fill_inputs";
        }
        return List.of(ClientTooltipComponent.create(Component.translatable(key).getVisualOrderText()));
    }

    @Override
    public boolean dropStack(RoutingNodeScreen screen, EmiIngredient stack, int x, int y) {
        int ghostSlot = slotAt(screen, x, y);
        if (ghostSlot < 0) {
            return false;
        }
        NeoVitaeCompat.Entries entries = NeoVitaeCompat.collect(List.of(stack));
        if (screen.isItemsTab() && !entries.items().isEmpty()) {
            NeoVitaeCompat.setItem(screen.getMenu(), ghostSlot, entries.items().get(0));
            return true;
        }
        if (screen.isFluidsTab() && !entries.fluids().isEmpty()) {
            NeoVitaeCompat.setFluid(screen.getMenu(), ghostSlot, entries.fluids().get(0));
            return true;
        }
        return false;
    }

    @Override
    public void render(RoutingNodeScreen screen, EmiIngredient dragged, GuiGraphics draw, int mouseX, int mouseY,
            float delta) {
        NeoVitaeCompat.Entries entries = NeoVitaeCompat.collect(List.of(dragged));
        boolean accepted = screen.isItemsTab() ? !entries.items().isEmpty()
                : screen.isFluidsTab() && !entries.fluids().isEmpty();
        if (!accepted) {
            return;
        }
        RoutingNodeMenu menu = screen.getMenu();
        for (int i = 0; i < RoutingNodeMenu.GHOST_SLOT_COUNT; i++) {
            Slot slot = menu.slots.get(i);
            if (slot.isActive()) {
                int left = screen.getGuiLeft() + slot.x - 1;
                int top = screen.getGuiTop() + slot.y - 1;
                draw.fill(left, top, left + 18, top + 18, HIGHLIGHT);
            }
        }
    }

    private static List<? extends EmiIngredient> source(RoutingNodeMenu menu, EmiRecipe recipe) {
        return menu.tile instanceof InputRoutingNodeBlockEntity ? recipe.getOutputs() : recipe.getInputs();
    }

    private static int slotAt(RoutingNodeScreen screen, int x, int y) {
        RoutingNodeMenu menu = screen.getMenu();
        for (int i = 0; i < RoutingNodeMenu.GHOST_SLOT_COUNT; i++) {
            Slot slot = menu.slots.get(i);
            int left = screen.getGuiLeft() + slot.x - 1;
            int top = screen.getGuiTop() + slot.y - 1;
            if (slot.isActive() && x >= left && x < left + 18 && y >= top && y < top + 18) {
                return i;
            }
        }
        return -1;
    }
}
