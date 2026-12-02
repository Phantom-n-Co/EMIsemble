package dev.wp.emisemble.compat.apotheosis.gem_cutting;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.shadowsoffire.apotheosis.socket.gem.Gem;
import dev.shadowsoffire.apotheosis.socket.gem.GemRegistry;
import dev.shadowsoffire.apotheosis.socket.gem.Purity;
import dev.wp.emisemble.porting.CyclingIngredient;
import dev.wp.emisemble.porting.IngredientAmounts;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class GemCuttingIngredients {
    private GemCuttingIngredients() {}

    public static List<Gem> eligibleGems(Purity purity) {
        List<Gem> gems = new ArrayList<>();
        for (Gem gem : sortedGems()) {
            if (purity.isAtLeast(gem.getMinPurity())) {
                gems.add(gem);
            }
        }
        return gems;
    }

    public static List<EmiStack> gemsAt(Purity purity) {
        List<EmiStack> stacks = new ArrayList<>();
        for (Gem gem : eligibleGems(purity)) {
            EmiStack stack = EmiStack.of(gem.toStack(purity));
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }

    public static List<EmiStack> upgraded(Purity from, Purity show) {
        List<EmiStack> stacks = new ArrayList<>();
        for (Gem gem : eligibleGems(from)) {
            EmiStack stack = EmiStack.of(gem.toStack(show));
            if (!stack.isEmpty()) {
                stacks.add(stack);
            }
        }
        return stacks;
    }

    public static EmiIngredient cycling(List<EmiStack> stacks) {
        if (stacks.isEmpty()) {
            return EmiStack.EMPTY;
        }
        return stacks.size() == 1 ? stacks.getFirst() : new CyclingIngredient(stacks);
    }

    public static EmiIngredient gems(Purity purity) {
        List<EmiStack> stacks = gemsAt(purity);
        return stacks.isEmpty() ? EmiStack.EMPTY : EmiIngredient.of(stacks, 1L);
    }

    public static List<Gem> sortedGems() {
        return GemRegistry.INSTANCE.getValues().stream()
                .sorted(Comparator.comparing(Gem::getId))
                .toList();
    }

    public static EmiIngredient sized(List<SizedIngredient> ingredients) {
        if (ingredients == null || ingredients.isEmpty()) {
            return EmiStack.EMPTY;
        }
        List<EmiIngredient> options = new ArrayList<>();
        long amount = -1;
        for (SizedIngredient sized : ingredients) {
            if (sized.ingredient().isEmpty()) {
                continue;
            }
            if (amount < 0) {
                amount = sized.count();
            }
            options.add(IngredientAmounts.of(sized));
        }
        if (options.isEmpty()) {
            return EmiStack.EMPTY;
        }
        if (options.size() == 1) {
            return options.getFirst();
        }
        long shared = amount;
        boolean uniform = options.stream().allMatch(option -> option.getAmount() == shared);
        return uniform ? EmiIngredient.of(options, shared) : new CyclingIngredient(options);
    }
}
