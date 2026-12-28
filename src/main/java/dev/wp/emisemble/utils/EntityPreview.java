package dev.wp.emisemble.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.Consumer;

/**
 * The host transform: {@code InventoryScreen}'s helper, sized by the entity's larger dimension and looking at the
 * cursor. A page that cannot create the entity falls back to drawing its name.
 */
public final class EntityPreview {
    private EntityPreview() {}

    public static LivingEntity create(ResourceLocation entityId, Consumer<LivingEntity> setup) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(entityId);
        Minecraft client = Minecraft.getInstance();
        if (type == null || client.level == null) {
            return null;
        }
        try {
            if (type.create(client.level) instanceof LivingEntity living) {
                if (setup != null) {
                    setup.accept(living);
                }
                return living;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** Drawn from the widget's own corner, which EMI has already moved to; the mouse is relative to that corner. */
    public static void draw(GuiGraphics draw, ResourceLocation entityId, LivingEntity entity, float mouseX, float mouseY,
                            int width, int height) {
        if (entity == null) {
            drawName(draw, entityId, width, height);
            return;
        }
        float centerX = width / 2.0F;
        float centerY = height / 2.0F;
        // Fit both dimensions: a wide animal (horse, cow) overflows a box sized on its height alone.
        float fit = Math.min((width - 4.0F) / Math.max(entity.getBbWidth(), 0.1F),
                (height - 4.0F) / Math.max(entity.getBbHeight(), 0.1F));
        float scale = Mth.clamp(fit, 4.0F, 30.0F);
        float lookX = (float) Math.atan((centerX - mouseX) / 40.0);
        float lookY = (float) Math.atan((centerY - mouseY) / 40.0);
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf camera = new Quaternionf().rotateX(lookY * 20.0F * (float) (Math.PI / 180.0));
        pose.mul(camera);
        float bodyRot = entity.yBodyRot;
        float yRot = entity.getYRot();
        float xRot = entity.getXRot();
        float headRotO = entity.yHeadRotO;
        float headRot = entity.yHeadRot;
        entity.yBodyRot = 180.0F + lookX * 20.0F;
        entity.setYRot(180.0F + lookX * 40.0F);
        entity.setXRot(-lookY * 20.0F);
        entity.yHeadRot = entity.getYRot();
        entity.yHeadRotO = entity.getYRot();
        Vector3f translate = new Vector3f(0.0F, entity.getBbHeight() / 2.0F, 0.0F);
        InventoryScreen.renderEntityInInventory(draw, centerX, centerY, scale / entity.getScale(), translate,
                pose, camera, entity);
        entity.yBodyRot = bodyRot;
        entity.setYRot(yRot);
        entity.setXRot(xRot);
        entity.yHeadRotO = headRotO;
        entity.yHeadRot = headRot;
    }

    public static List<ClientTooltipComponent> tooltip(ResourceLocation entityId) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(entityId);
        return type == null ? List.of()
                : List.of(ClientTooltipComponent.create(type.getDescription().getVisualOrderText()));
    }

    private static void drawName(GuiGraphics draw, ResourceLocation entityId, int width, int height) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(entityId);
        if (type == null) {
            return;
        }
        Component name = type.getDescription();
        int textWidth = Minecraft.getInstance().font.width(name);
        float centerX = width / 2.0F;
        float centerY = height / 2.0F;
        if (textWidth <= width - 2) {
            draw.drawString(Minecraft.getInstance().font, name, (int) centerX - textWidth / 2, (int) centerY - 4,
                    0xFFFFFF);
            return;
        }
        draw.pose().pushPose();
        float scale = (width - 2.0F) / textWidth;
        draw.pose().translate(centerX, centerY, 0.0F);
        draw.pose().scale(scale, scale, 1.0F);
        draw.drawString(Minecraft.getInstance().font, name, -textWidth / 2, -4, 0xFFFFFF);
        draw.pose().popPose();
    }
}
