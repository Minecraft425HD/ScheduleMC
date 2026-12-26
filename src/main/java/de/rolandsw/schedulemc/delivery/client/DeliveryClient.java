package de.rolandsw.schedulemc.delivery.client;

import de.rolandsw.schedulemc.client.screen.apps.OrderAppScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/** Verteilt die Serverdaten auf die passenden Fenster. */
@OnlyIn(Dist.CLIENT)
public final class DeliveryClient {

    private DeliveryClient() {
    }

    public static void receive(String kind, CompoundTag data) {
        Minecraft minecraft = Minecraft.getInstance();
        switch (kind) {
            case "order" -> {
                if (minecraft.screen instanceof OrderAppScreen screen) screen.update(data);
            }
            case "shop" -> {
                if (minecraft.screen instanceof ShopOwnerScreen screen) screen.update(data);
                else minecraft.setScreen(new ShopOwnerScreen(data));
            }
            case "hire" -> {
                if (minecraft.screen instanceof HireStaffScreen screen) screen.update(data);
            }
            default -> {
            }
        }
    }

    public static ItemStack stack(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location == null ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.get(location));
    }
}
