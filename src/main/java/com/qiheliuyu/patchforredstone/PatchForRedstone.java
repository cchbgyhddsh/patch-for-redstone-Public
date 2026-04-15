package com.qiheliuyu.patchforredstone;

import com.qiheliuyu.patchforredstone.util.CopperBuffManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.block.BlockState;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.dispenser.FallibleItemDispenserBehavior;
import net.minecraft.item.HoneycombItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPointer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldEvents;
import net.minecraft.world.event.GameEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

public class PatchForRedstone implements ModInitializer {
	public static final String MOD_ID = "patch-for-redstone";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// 1. 注册世界结算 Tick 事件 (外部时钟信号)
		ServerTickEvents.END_WORLD_TICK.register(world -> {
			CopperBuffManager buffManager = CopperBuffManager.getServerState(world);
			buffManager.tick(world, world.getTime());
		});

		// 2. 注册玩家右键方块拦截 (处理手动涂蜡与蹲下放置逻辑)
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			ItemStack stack = player.getStackInHand(hand);

			// 仅处理手中拿着树脂的情况
			if (stack.isOf(Items.RESIN_CLUMP)) {
				// 如果玩家蹲下，返回 PASS，交给原版执行放置树脂的逻辑
				if (player.isSneaking()) {
					return ActionResult.PASS;
				}

				BlockPos pos = hitResult.getBlockPos();
				BlockState state = world.getBlockState(pos);

				// 检查方块是否可以涂蜡
				Optional<BlockState> waxedState = HoneycombItem.getWaxedState(state);
				if (waxedState.isPresent()) {

					// 仅在服务端执行触发成就进度
					if (player instanceof ServerPlayerEntity serverPlayer) {
						Criteria.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
					}

					// 非创造模式消耗1个树脂 (客户端和服务端同时执行以确保手持物品预测正确)
					if (!player.isCreative()) {
						stack.decrement(1);
					}

					// 设置涂蜡后的方块并触发事件 (客户端服务端同时执行)
					// 11 = Block.NOTIFY_ALL | Block.REDRAW_ON_MAIN_THREAD (更新并重绘)
					world.setBlockState(pos, waxedState.get(), 11);
					world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(player, waxedState.get()));

					// 播放涂蜡事件：音效与橙色粒子
					// 客户端执行时：自己能听到和看到。
					// 服务端执行时：广播给除操作者(player)以外的其他所有玩家。
					world.syncWorldEvent(player, WorldEvents.BLOCK_WAXED, pos, 0);

					// 返回 SUCCESS 阻止原版放置行为并让玩家正确播放挥手动画
					return ActionResult.SUCCESS;
				}
			}
			return ActionResult.PASS;
		});

		// 3. 注册树脂发射器自动涂蜡行为
		DispenserBlock.registerBehavior(Items.RESIN_CLUMP, new FallibleItemDispenserBehavior() {
			@Override
			protected ItemStack dispenseSilently(BlockPointer pointer, ItemStack stack) {
				this.setSuccess(false);
				ServerWorld world = pointer.world();
				BlockPos targetPos = pointer.pos().offset(pointer.state().get(DispenserBlock.FACING));
				BlockState targetState = world.getBlockState(targetPos);

				Optional<BlockState> waxedState = HoneycombItem.getWaxedState(targetState);
				if (waxedState.isPresent()) {
					world.setBlockState(targetPos, waxedState.get(), 11);
					// 发射器没有具体玩家实体，直接广播给所有玩家
					world.syncWorldEvent(WorldEvents.BLOCK_WAXED, targetPos, 0);
					stack.decrement(1);
					this.setSuccess(true);
				}
				return stack;
			}
		});

		LOGGER.info("Patch For Redstone initialized!");
	}
}
