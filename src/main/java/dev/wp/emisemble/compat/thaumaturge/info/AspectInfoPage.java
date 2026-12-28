package dev.wp.emisemble.compat.thaumaturge.info;

import com.leclowndu93150.thaumaturge.api.aspect.AspectComponents;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.wp.emisemble.compat.thaumaturge.AspectEmiStack;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Reads the description when the page opens: the host only masks an undiscovered aspect on the render thread. */
final class AspectInfoPage extends EmiInfoRecipe {
    private final Holder<IAspect> aspect;

    AspectInfoPage(Holder<IAspect> aspect, ResourceLocation id) {
        super(List.of(new AspectEmiStack(aspect, 1)), List.of(AspectComponents.description(aspect)), id);
        this.aspect = aspect;
    }

    private EmiInfoRecipe current() {
        return new EmiInfoRecipe(getInputs(), List.of(AspectComponents.description(aspect)), getId());
    }

    @Override
    public int getDisplayHeight() {
        return current().getDisplayHeight();
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        current().addWidgets(widgets);
    }
}
