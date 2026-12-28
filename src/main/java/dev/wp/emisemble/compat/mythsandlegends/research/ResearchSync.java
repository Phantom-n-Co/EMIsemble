package dev.wp.emisemble.compat.mythsandlegends.research;

import com.ovinter.mythsandlegends.api.research.EnchantedBookReward;
import com.ovinter.mythsandlegends.api.research.IngredientDefinition;
import com.ovinter.mythsandlegends.api.research.ItemReward;
import com.ovinter.mythsandlegends.api.research.PotionReward;
import com.ovinter.mythsandlegends.api.research.RecipeReward;
import com.ovinter.mythsandlegends.api.research.ResearchDefinition;
import com.ovinter.mythsandlegends.api.research.ResearchManager;
import com.ovinter.mythsandlegends.api.research.Reward;
import com.ovinter.mythsandlegends.item.custom.ResearchNotesItem;
import dev.wp.emisemble.Emisemble;
import dev.wp.emisemble.network.Payloads;
import dev.wp.emisemble.network.ResearchPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Myths &amp; Legends builds its research table in a server-side reload listener, so an integrated server has it and a
 * remote one has to send it. The page data is pre-built here because the host's definition has no codec.
 */
public final class ResearchSync {
    @Nullable
    private static volatile List<ResearchPayload.Entry> synced;

    private ResearchSync() {}

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        // Checked before any host type is touched, so a server without Myths & Legends never loads one.
        if (!Emisemble.isAvailable("mythsandlegends")) {
            return;
        }
        Payloads.sync(event, payload(event.getPlayerList().getServer().registryAccess()));
    }

    private static ResearchPayload payload(RegistryAccess access) {
        List<ResearchPayload.Entry> entries = new ArrayList<>();
        for (ResearchDefinition definition : ResearchManager.getAll()) {
            entries.add(entry(definition, access));
        }
        return new ResearchPayload(entries);
    }

    public static ResearchPayload.Entry entry(ResearchDefinition definition, RegistryAccess access) {
        List<ResearchPayload.Input> inputs = new ArrayList<>();
        for (IngredientDefinition ingredient : definition.ingredients()) {
            ItemStack display = ingredient.item() == null ? ItemStack.EMPTY : ingredient.createDisplayStack();
            inputs.add(new ResearchPayload.Input(display, ingredient.tag(), ingredient.count()));
        }
        List<ItemStack> rewards = new ArrayList<>();
        List<Integer> counts = new ArrayList<>();
        boolean notesDrawn = false;
        for (Reward reward : definition.rewards()) {
            ItemStack stack;
            int count = 1;
            if (reward instanceof ItemReward item) {
                stack = item.stack().copy();
                count = item.count();
            } else if (reward instanceof RecipeReward) {
                if (notesDrawn) {
                    continue;
                }
                stack = ResearchNotesItem.create(definition.id());
                notesDrawn = true;
            } else if (reward instanceof EnchantedBookReward book) {
                stack = enchantedBook(book, access);
                count = book.count();
            } else if (reward instanceof PotionReward potion) {
                stack = potionStack(potion, access);
                count = potion.count();
            } else {
                continue;
            }
            if (stack.isEmpty()) {
                continue;
            }
            rewards.add(stack);
            counts.add(count);
        }
        return new ResearchPayload.Entry(definition.id(), definition.name(), definition.requiredRank(),
                definition.researchTime(), definition.repeatable(), List.copyOf(inputs), List.copyOf(rewards),
                List.copyOf(counts));
    }

    /** What the server sent, or the host's own definitions in single player. */
    public static List<ResearchPayload.Entry> views() {
        List<ResearchPayload.Entry> sent = synced;
        if (sent != null) {
            return sent;
        }
        Minecraft client = Minecraft.getInstance();
        if (!client.hasSingleplayerServer() || client.level == null) {
            return List.of();
        }
        List<ResearchPayload.Entry> entries = new ArrayList<>();
        for (ResearchDefinition definition : List.copyOf(ResearchManager.getAll())) {
            entries.add(entry(definition, client.level.registryAccess()));
        }
        return entries;
    }

    public static void accept(ResearchPayload payload) {
        synced = List.copyOf(payload.entries());
    }

    public static void clear() {
        synced = null;
    }

    private static ItemStack enchantedBook(EnchantedBookReward reward, RegistryAccess access) {
        ItemStack stack = new ItemStack(Items.ENCHANTED_BOOK, reward.count());
        if (access == null) {
            return stack;
        }
        access.registryOrThrow(Registries.ENCHANTMENT)
                .getHolder(ResourceKey.create(Registries.ENCHANTMENT, reward.enchantment()))
                .ifPresent(holder -> stack.enchant(holder, reward.level()));
        return stack;
    }

    private static ItemStack potionStack(PotionReward reward, RegistryAccess access) {
        ItemStack stack = new ItemStack(reward.container().item(), reward.count());
        if (access == null) {
            return stack;
        }
        if (reward.potionId() != null) {
            access.registryOrThrow(Registries.POTION)
                    .getHolder(ResourceKey.create(Registries.POTION, reward.potionId()))
                    .ifPresent(holder -> stack.set(DataComponents.POTION_CONTENTS, new PotionContents(holder)));
            return stack;
        }
        List<MobEffectInstance> effects = new ArrayList<>();
        for (PotionReward.CustomEffect effect : reward.customEffects()) {
            access.registryOrThrow(Registries.MOB_EFFECT)
                    .getHolder(ResourceKey.create(Registries.MOB_EFFECT, effect.effect()))
                    .ifPresent(holder -> effects.add(new MobEffectInstance(holder, effect.duration(),
                            effect.amplifier())));
        }
        stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.empty(), effects));
        return stack;
    }
}
