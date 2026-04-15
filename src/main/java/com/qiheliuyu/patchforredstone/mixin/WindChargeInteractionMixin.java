package com.qiheliuyu.patchforredstone.mixin;

import net.minecraft.block.*;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.AbstractWindChargeEntity;
import net.minecraft.entity.projectile.BreezeWindChargeEntity;
import net.minecraft.entity.projectile.WindChargeEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWindChargeEntity.class)
public abstract class WindChargeInteractionMixin {

    // 使用 At("HEAD") 避免指令解析失败，这在处理碰撞逻辑时非常稳定
    @Inject(method = "onCollision", at = @At("HEAD"))
    private void onWindChargeExplode(HitResult hitResult, CallbackInfo ci) {
        Entity entity = (Entity) (Object) this;
        World world = entity.getEntityWorld();

        // 仅在服务器端处理逻辑
        if (world.isClient()) return;

        // 根据实体类型动态确定半径
        double radius;
        if (entity instanceof BreezeWindChargeEntity) {
            radius = 3.0; // 旋风人风弹
        } else if (entity instanceof WindChargeEntity) {
            radius = 1.2; // 玩家风弹
        } else {
            radius = 1.2; // 默认 fallback
        }

        Vec3d center = entity.getEntityPos();
        double radiusSq = radius * radius;
        int blockRadius = (int) Math.ceil(radius);
        BlockPos centerPos = entity.getBlockPos();

        // 扫描爆炸范围
        for (BlockPos pos : BlockPos.iterate(
                centerPos.add(-blockRadius, -blockRadius, -blockRadius),
                centerPos.add(blockRadius, blockRadius, blockRadius)
        )) {
            // 球形距离判定
            if (pos.getSquaredDistance(center.x, center.y, center.z) <= radiusSq) {
                applyInteraction(world, pos.toImmutable());
            }
        }
    }

    @Unique
    private void applyInteraction(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        Block block = state.getBlock();

        // 红石比较器：切换模式
        if (block instanceof ComparatorBlock) {
            ComparatorMode mode = state.get(ComparatorBlock.MODE) == ComparatorMode.COMPARE ? ComparatorMode.SUBTRACT : ComparatorMode.COMPARE;
            world.setBlockState(pos, state.with(ComparatorBlock.MODE, mode), Block.NOTIFY_LISTENERS);
            world.playSound(null, pos, SoundEvents.BLOCK_COMPARATOR_CLICK, SoundCategory.BLOCKS, 1.0f, 1.0f);
        }
        // 红石中继器：循环调整延迟
        else if (block instanceof RepeaterBlock) {
            int delay = state.get(RepeaterBlock.DELAY);
            int newDelay = delay > 1 ? delay - 1 : 4;
            world.setBlockState(pos, state.with(RepeaterBlock.DELAY, newDelay), Block.NOTIFY_LISTENERS);
            world.playSound(null, pos, SoundEvents.BLOCK_COMPARATOR_CLICK, SoundCategory.BLOCKS, 1.0f, 1.0f);
        }
        // 音符盒：循环切换音调
        else if (block instanceof NoteBlock) {
            int note = state.get(NoteBlock.NOTE);
            int newNote = note > 0 ? note - 1 : 24;
            world.setBlockState(pos, state.with(NoteBlock.NOTE, newNote), Block.NOTIFY_LISTENERS);
            // 触发音符播放视觉效果
            world.addSyncedBlockEvent(pos, block, 0, 0);
        }
        // 阳光探测器：切换反向模式
        else if (block instanceof DaylightDetectorBlock) {
            boolean inverted = state.get(DaylightDetectorBlock.INVERTED);
            world.setBlockState(pos, state.with(DaylightDetectorBlock.INVERTED, !inverted), Block.NOTIFY_LISTENERS);
            world.playSound(null, pos, SoundEvents.BLOCK_COMPARATOR_CLICK, SoundCategory.BLOCKS, 1.0f, 0.8f);
        }
        // 营火：灭火
        else if (block instanceof CampfireBlock) {
            if (state.get(CampfireBlock.LIT)) {
                world.setBlockState(pos, state.with(CampfireBlock.LIT, false), Block.NOTIFY_ALL);
                world.playSound(null, pos, SoundEvents.ENTITY_GENERIC_EXTINGUISH_FIRE, SoundCategory.BLOCKS, 0.5f, 2.0f);
            }
        }
    }
}
