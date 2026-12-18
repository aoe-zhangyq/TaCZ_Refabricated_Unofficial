package com.tacz.guns.client.gameplay;

import com.tacz.guns.api.PersonalStorage;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.List;

public interface StorageClient {
    final class Registry {
        private static StorageClient provider = new StorageClient() {};
        private Registry() {}
    }

    static void register(StorageClient provider) { Registry.provider = java.util.Objects.requireNonNull(provider); }
    static StorageClient get() { return Registry.provider; }

    default int count(Player player, int menuId, Ingredient ingredient) { return 0; }
    default Parts open(Runnable refresh) { return Parts.EMPTY; }

    interface Parts {
        Parts EMPTY = new Parts() {};
        default List<ItemStack> items() { return List.of(); }
        default void install(int index) {}
    }

    public static float zoom(LivingEntity shooter, IGun gun, ItemStack stack) {
        float base = gun.getAimingZoom(stack);
        return PersonalStorage.get().bound(shooter) && TimelessAPI.getClientGunIndex(gun.getGunId(stack))
                .filter(index -> "sniper".equals(index.getType())).isPresent() ? base + 8f : base;
    }
}
