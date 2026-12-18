package com.tacz.guns.client.input;

import cn.sh1rocu.tacz.api.event.InputEvent;
import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.config.util.InteractKeyConfigRead;
import com.tacz.guns.util.InputExtraCheck;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
import static com.mojang.blaze3d.platform.InputConstants.PRESS;

public final class RightClickBlockInteraction {
    private RightClickBlockInteraction() {}

    public static boolean shouldCancel(InputEvent.MouseButton.Pre event) {
        if (event.isCanceled()) {
            return true;
        }
        if (event.getButton() != MOUSE_BUTTON_RIGHT || event.getAction() != PRESS
                || !AimKey.AIM_KEY.matches(InputConstants.Type.MOUSE.getOrCreate(event.getButton()))
                || !InputExtraCheck.isInGame()) {
            return false;
        }

        var client = Minecraft.getInstance();
        var player = client.player;
        if (player == null || client.level == null || client.gameMode == null || player.isSpectator()
                || player.isHandsBusy() || player.isUsingItem() || client.gameMode.isDestroying()
                || !IGun.mainHandHoldGun(player)
                || !(client.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !player.isWithinBlockInteractionRange(hit.getBlockPos(), 0.0)) {
            return false;
        }

        var state = client.level.getBlockState(hit.getBlockPos());
        if (!isRightClickTarget(state) || !InteractKeyConfigRead.canInteractBlock(state)) {
            return false;
        }

        var hand = InteractionHand.MAIN_HAND;
        var animation = player.getMainHandItem().getInteractAnimation();
        var result = client.gameMode.useItemOn(player, hand, hit);
        if (result instanceof InteractionResult.Success success
                && success.swingSource() == InteractionResult.SwingSource.PREDICTED) {
            player.swing(hand, animation, false);
        }
        // Consuming the down event keeps both vanilla use and TaCZ's held aim from queuing it again.
        return true;
    }

    private static boolean isRightClickTarget(BlockState state) {
        return state.is(BlockTags.WOODEN_DOORS) || state.is(BlockTags.WOODEN_TRAPDOORS)
                || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.BUTTONS) || state.is(Blocks.LEVER);
    }
}
