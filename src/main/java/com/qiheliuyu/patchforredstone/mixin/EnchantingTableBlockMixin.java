package com.qiheliuyu.patchforredstone.mixin;

import com.qiheliuyu.patchforredstone.util.IEnchantingTableRedstone;
import com.qiheliuyu.patchforredstone.util.MultiModeSignalProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.EnchantingTableBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantingTableBlock.class)
public class EnchantingTableBlockMixin implements MultiModeSignalProvider {

    // 修复1：必须移除 @Unique，替换为 @Override，才能真正覆盖原版 AbstractBlock 的方法
    @SuppressWarnings("deprecation")
    public boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    // 修复1：移除 @Unique，替换为 @Override
    @SuppressWarnings("deprecation")
    public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        return patch_for_redstone$getSignalForMode(state, world, pos, ComparatorMode.COMPARE);
    }

    @Override
    public int patch_for_redstone$getSignalForMode(BlockState state, World world, BlockPos pos, ComparatorMode mode) {
        if (mode == ComparatorMode.COMPARE) {
            return getBookshelfCount(world, pos);
        } else {
            return getBookFacingClock(world, pos);
        }
    }

    // 修复1核心：原版附魔台只有客户端 Tick。我们需要注入一个服务端 Tick 用于实时检测红石信号改变
    @Inject(method = "getTicker", at = @At("HEAD"), cancellable = true)
    private <T extends BlockEntity> void patch_for_redstone$addServerTicker(
            World world, BlockState state, BlockEntityType<T> type, CallbackInfoReturnable<BlockEntityTicker<T>> cir) {

        if (!world.isClient() && type == BlockEntityType.ENCHANTING_TABLE) {
            cir.setReturnValue((w, p, s, be) -> {
                if (be instanceof IEnchantingTableRedstone redstoneBE) {
                    redstoneBE.patch_for_redstone$checkRedstone(w, p, s);
                }
            });
        }
    }

    @Unique
    private int getBookshelfCount(World world, BlockPos pos) {
        int count = 0;
        for (int dz = -2; dz <= 2; ++dz) {
            for (int dx = -2; dx <= 2; ++dx) {
                if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
                    for (int dy = 0; dy <= 1; ++dy) {
                        BlockPos providerPos = pos.add(dx, dy, dz);
                        BlockPos middlePos = pos.add(dx / 2, dy, dz / 2);

                        if (world.getBlockState(providerPos).isIn(BlockTags.ENCHANTMENT_POWER_PROVIDER) &&
                                world.getBlockState(middlePos).isIn(BlockTags.ENCHANTMENT_POWER_TRANSMITTER)) {
                            count++;
                            if (count >= 15) {
                                return 15;
                            }
                        }
                    }
                }
            }
        }
        return count;
    }

    @Unique
    private int getBookFacingClock(World world, BlockPos pos) {
        // 修复2：将 8.0 改为 3.0。原版 EnchantingTableBlockEntity 控制书本打开的半径就是 3.0。
        PlayerEntity player = world.getClosestPlayer(
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3.0, false
        );

        if (player == null) {
            return 0;
        }

        double dx = player.getX() - (pos.getX() + 0.5);
        double dz = player.getZ() - (pos.getZ() + 0.5);

        double angleRad = MathHelper.atan2(dz, dx);
        double angleDeg = Math.toDegrees(angleRad);

        double fromNorth = (angleDeg + 90.0) % 360.0;
        if (fromNorth < 0) {
            fromNorth += 360.0;
        }

        int hour = (int) Math.round(fromNorth / 30.0);

        if (hour == 0 || hour == 12) {
            return 12;
        }

        return hour;
    }
}
