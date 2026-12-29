package dev.wp.emisemble.utils;

import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.render.EmiRender;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class CyclingIngredient implements EmiIngredient {
    private static final ResourceLocation WIDGETS =
            ResourceLocation.fromNamespaceAndPath("emi", "textures/gui/widgets.png");
    private static final int MAX_ITEMS = 23;
    private static final int COLUMNS = 8;
    private static final int CELL = 18;

    private final List<EmiIngredient> options;
    private final List<EmiStack> emiStacks;
    private final long amount;
    private float chance = 1;

    public CyclingIngredient(List<? extends EmiIngredient> options) {
        this.options = List.copyOf(options);
        List<EmiStack> stacks = new ArrayList<>();
        long largest = 1;
        for (EmiIngredient option : options) {
            stacks.addAll(option.getEmiStacks());
            largest = Math.max(largest, option.getAmount());
        }
        this.emiStacks = List.copyOf(stacks);
        this.amount = largest;
    }

    public static EmiIngredient fromItems(List<ItemStack> stacks) {
        List<EmiIngredient> options = new ArrayList<>(stacks.size());
        for (ItemStack stack : stacks) {
            EmiStack option = EmiStack.of(stack);
            if (option.isEmpty() || contains(options, option)) {
                continue;
            }
            options.add(option);
        }
        if (options.isEmpty()) {
            return EmiStack.EMPTY;
        }
        return options.size() == 1 ? options.getFirst() : new CyclingIngredient(options);
    }

    public static EmiIngredient payable(EmiIngredient ingredient, EmiPlayerInventory inventory) {
        if (!(ingredient instanceof CyclingIngredient cycling)) {
            return ingredient;
        }
        for (EmiIngredient option : cycling.options) {
            for (EmiStack stack : option.getEmiStacks()) {
                EmiStack held = inventory.inventory.get(stack);
                if (held != null && held.getAmount() >= option.getAmount()) {
                    return option;
                }
            }
        }
        return ingredient;
    }

    private static boolean contains(List<EmiIngredient> options, EmiStack stack) {
        for (EmiIngredient option : options) {
            for (EmiStack candidate : option.getEmiStacks()) {
                if (candidate.isEqual(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    private EmiIngredient current() {
        return options.get((int) (System.currentTimeMillis() / 1000 % options.size()));
    }

    @Override
    public List<EmiStack> getEmiStacks() {
        return emiStacks;
    }

    @Override
    public EmiIngredient copy() {
        CyclingIngredient copy = new CyclingIngredient(options);
        copy.chance = chance;
        return copy;
    }

    @Override
    public long getAmount() {
        return amount;
    }

    @Override
    public EmiIngredient setAmount(long amount) {
        return this;
    }

    @Override
    public float getChance() {
        return chance;
    }

    @Override
    public EmiIngredient setChance(float chance) {
        this.chance = chance;
        return this;
    }

    @Override
    public void render(GuiGraphics draw, int x, int y, float delta, int flags) {
        if (options.isEmpty()) {
            return;
        }
        current().render(draw, x, y, delta, flags & ~RENDER_INGREDIENT);
        if (options.size() > 1 && (flags & RENDER_INGREDIENT) != 0) {
            EmiRender.renderIngredientIcon(this, draw, x, y);
        }
    }

    @Override
    public List<ClientTooltipComponent> getTooltip() {
        if (options.isEmpty()) {
            return List.of();
        }
        List<ClientTooltipComponent> tooltip = new ArrayList<>();
        tooltip.add(ClientTooltipComponent.create(Component.translatable("tooltip.emi.accepts").getVisualOrderText()));
        tooltip.add(new Grid(options));
        tooltip.addAll(current().getTooltip());
        return tooltip;
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof CyclingIngredient other && other.emiStacks.equals(this.emiStacks);
    }

    @Override
    public int hashCode() {
        return emiStacks.hashCode();
    }

    private static final class Grid implements ClientTooltipComponent {
        private final List<EmiIngredient> options;

        private Grid(List<EmiIngredient> options) {
            this.options = options;
        }

        @Override
        public int getHeight() {
            return (getCells() + COLUMNS - 1) / COLUMNS * CELL;
        }

        @Override
        public int getWidth(Font font) {
            return Math.min(getCells(), COLUMNS) * CELL;
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics draw) {
            int shown = Math.min(this.options.size(), MAX_ITEMS);
            for (int i = 0; i < shown; i++) {
                this.options.get(i).render(draw, x + (i % COLUMNS) * CELL, y + (i / COLUMNS) * CELL, 0.0F, -1);
            }
            if (this.options.size() > MAX_ITEMS) {
                int cellX = x + (MAX_ITEMS % COLUMNS) * CELL;
                int cellY = y + (MAX_ITEMS / COLUMNS) * CELL;
                draw.blit(WIDGETS, cellX + (CELL - 9) / 2, cellY + (CELL - 3) / 2, 0, 192, 9, 3);
            }
        }

        private int getCells() {
            return Math.min(this.options.size(), MAX_ITEMS + 1);
        }
    }
}
