package com.qiheliuyu.patchforredstone.mixin;

import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.HoneycombItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldEvents;
import net.minecraft.world.event.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public class ResinClumpMixin {
    @Inject(method = "useOnBlock", at = @At("HEAD"), cancellable = true)
    public void useOnBlockWithResin(ItemUsageContext context, CallbackInfoReturnable<ActionResult> cir) {
        Item item = (Item) (Object) this;

        if (item == Items.RESIN_CLUMP) {
            PlayerEntity playerEntity = context.getPlayer();

            // 如果玩家按下潜行键(蹲下)，则跳过涂蜡逻辑，执行原版的放置行为
            if (playerEntity != null && playerEntity.isSneaking()) {
                return;
            }

            World world = context.getWorld();
            BlockPos blockPos = context.getBlockPos();
            BlockState blockState = world.getBlockState(blockPos);

            // 尝试获取涂蜡后的状态
            HoneycombItem.getWaxedState(blockState).ifPresent(state -> {
                ItemStack itemStack = context.getStack();

                // 触发玩家成就进度
                if (playerEntity instanceof ServerPlayerEntity serverPlayer) {
                    Criteria.ITEM_USED_ON_BLOCK.trigger(serverPlayer, blockPos, itemStack);
                }

                // 消耗物品并更新方块
                itemStack.decrement(1);
                world.setBlockState(blockPos, state, 11);
                world.emitGameEvent(GameEvent.BLOCK_CHANGE, blockPos, GameEvent.Emitter.of(playerEntity, state));

                // 播放涂蜡事件（音效与粒子）
                world.syncWorldEvent(playerEntity, WorldEvents.BLOCK_WAXED, blockPos, 0);

                // 成功涂蜡后返回，阻止原本的放置行为
                cir.setReturnValue(ActionResult.SUCCESS);
            });
        }
    }
}
