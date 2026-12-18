package com.tacz.guns.api;

import cn.sh1rocu.tacz.util.itemhandler.IItemHandler;
import com.tacz.guns.crafting.GunSmithTableRecipe;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Optional personal storage. Never replaces an explicit AmmoSource or handles unloaded rounds. */
public interface PersonalStorage {
    final class Registry {
        private static PersonalStorage provider = new PersonalStorage() {};
        private Registry() {}
    }

    static void register(PersonalStorage provider) {
        Registry.provider = java.util.Objects.requireNonNull(provider);
    }

    static PersonalStorage get() {
        return Registry.provider;
    }

    default boolean bound(LivingEntity entity) { return false; }
    default boolean hasAmmo(LivingEntity entity, ItemStack gun) { return false; }
    default int consume(LivingEntity entity, ItemStack gun, int requested) { return 0; }
    default int reserve(LivingEntity entity, ItemStack gun) { return 0; }

    enum Payment { PASS, PAID, MISSING }

    /** PASS leaves normal inventory payment to the menu. PAID covers the entire recipe. */
    default Payment pay(ServerPlayer player, GunSmithTableRecipe recipe, IItemHandler inventory) {
        return Payment.PASS;
    }
}
