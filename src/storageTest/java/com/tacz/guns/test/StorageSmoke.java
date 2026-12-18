package com.tacz.guns.test;

import com.tacz.guns.api.PersonalStorage;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.init.ModItems;
import com.tacz.guns.inventory.GunSmithTableMenu;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.natte.bankstorage.BankStorage;
import net.natte.bankstorage.compat.TaczJeiVariant;
import net.natte.bankstorage.world.BankStateSaverAndLoader;
import java.util.HashSet;
import java.util.Map;

public final class StorageSmoke {
    @GameTest
    public void inventoryBeforePersonalStorage(GameTestHelper test) {
        var player = FakePlayer.get(test.getLevel());
        player.setGameMode(GameType.SURVIVAL);
        var inv = player.getInventory();
        inv.clearContent();
        var state = BankStateSaverAndLoader.getServerStateSaverAndLoader(test.getLevel().getServer());
        var bank = state.get(state.getOrCreatePlayerBank(player.getUUID()));
        player.setAttached(BankStorage.BOUND, true);
        test.assertTrue(PersonalStorage.get().bound(player), "Storage provider missing");
        var feeds = new HashSet<Boolean>();
        for (var entry : TimelessAPI.getAllCommonGunIndex()) {
            var id = entry.getKey();
            if (!id.equals(Identifier.parse("tacz:ak47")) && !id.equals(Identifier.parse("tacz:minigun"))) continue;
            var gun = GunItemBuilder.create().setId(id).build();
            var item = (IGun) gun.getItem();
            if (item.useDummyAmmo(gun) || !feeds.add(item.useInventoryAmmo(gun))) continue;
            test.assertTrue(TaczJeiVariant.key(Identifier.parse("tacz:modern_kinetic_gun"), gun).equals(id.toString()), "Gun variant");
            var ammoId = entry.getValue().getGunData().getAmmoId();
            var loose = new ItemStack(ModItems.AMMO, 2);
            ((IAmmo) loose.getItem()).setAmmoId(loose, ammoId);
            inv.setItem(1, loose);
            var stack = new ItemStack(ModItems.AMMO_BOX);
            var box = (IAmmoBox) stack.getItem();
            box.setAmmoId(stack, ammoId);
            box.setAmmoCount(stack, 5);
            bank.setItem(0, stack);
            test.assertTrue(AmmoSourceRegistry.consumeAmmo(player, gun, 3) == 3 && inv.isEmpty()
                    && box.getAmmoCount(bank.getItem(0)) == 4, "Wrong debit " + id);
            test.assertTrue(AmmoSourceRegistry.hasAmmo(player, gun)
                    && AmmoSourceRegistry.consumeAmmo(player, gun, 9) == 4
                    && !AmmoSourceRegistry.hasAmmo(player, gun), "Empty box " + id);
            box.setAmmoId(stack, ammoId);
            box.setAmmoCount(stack, 5);
            bank.setItem(0, stack.copyWithCount(2));
            test.assertTrue(AmmoSourceRegistry.consumeAmmo(player, gun, 1) == 1
                    && AmmoSourceRegistry.consumeAmmo(player, gun, 10) == 9
                    && !AmmoSourceRegistry.hasAmmo(player, gun), "Stacked boxes " + id);
            bank.clearContent();
        }
        test.assertTrue(feeds.size() == 2, "Missing feed mode");
        var tables = Map.of("gun", "gun_smith_table", "ammo", "ammo_workbench", "attachments", "attachment_workbench");
        var tested = new HashSet<String>();
        for (var entry : TimelessAPI.getAllRecipes().entrySet()) {
            var id = entry.getKey();
            var recipe = entry.getValue();
            var group = id.getPath().split("/", 2)[0];
            if (!id.getNamespace().equals("tacz") || !tables.containsKey(group) || !tested.add(group)) continue;
            var menu = new GunSmithTableMenu(1, inv, Identifier.fromNamespaceAndPath("tacz", tables.get(group)));
            int slot = 0;
            for (var input : recipe.getInputs()) {
                var stack = new ItemStack(input.getIngredientOrThrow().items().findFirst().orElseThrow().value(), input.getCount());
                bank.setItem(slot++, stack);
            }
            var first = bank.getItem(0).copy();
            bank.removeItem(0, 1);
            var before = bank.getRevision();
            menu.doCraft(id, player);
            test.assertTrue(before == bank.getRevision(), "Partial debit on missing material " + id);
            bank.setItem(0, first.copy());
            inv.setItem(0, first.copyWithCount(1));
            menu.doCraft(id, player);
            test.assertTrue(inv.isEmpty() && bank.getItem(0).getCount() == 1, "Wrong inventory priority " + id);
            for (int i = 1; i < slot; i++) test.assertTrue(bank.getItem(i).isEmpty(), "Missing debit " + id);
            bank.setItem(0, ItemStack.EMPTY);
        }
        test.assertTrue(tested.size() == 3, "Missing table");
        com.tacz.guns.GunMod.LOGGER.info("Personal storage verified for AK47, minigun and {}", tested);
        test.succeed();
    }
}
