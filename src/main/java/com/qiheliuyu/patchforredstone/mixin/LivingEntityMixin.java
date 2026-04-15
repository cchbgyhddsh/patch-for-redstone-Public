package com.qiheliuyu.patchforredstone.mixin;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.TeleportTarget;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void onDamage(ServerWorld world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity entity = (LivingEntity)(Object)this;

        if (!(entity instanceof ServerPlayerEntity serverPlayer)) {
            return;
        }

        if (serverPlayer.getHealth() - amount > 0.0F) {
            return;
        }

        Hand totemHand = null;
        ItemStack totemStack = null;

        for (Hand hand : Hand.values()) {
            ItemStack stack = serverPlayer.getStackInHand(hand);
            if (stack.isOf(Items.RECOVERY_COMPASS)) {
                totemHand = hand;
                totemStack = stack;
                break;
            }
        }

        if (totemHand == null || totemStack == null) {
            return;
        }

        world.sendEntityStatus(serverPlayer, EntityStatuses.USE_TOTEM_OF_UNDYING);

        totemStack.decrement(1);
        ItemStack compass = new ItemStack(Items.COMPASS);
        if (totemStack.isEmpty()) {
            serverPlayer.setStackInHand(totemHand, compass);
        } else if (!serverPlayer.getInventory().insertStack(compass)) {
            serverPlayer.dropItem(compass, false);
        }

        serverPlayer.setHealth(serverPlayer.getMaxHealth());
        serverPlayer.clearStatusEffects();

        serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 800, 0));
        serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 800, 0));
        serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 800, 0));
        serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 800, 0));
        serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 800, 1));
        serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 800, 1));
        serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 800, 1));
        serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 800, 3));
        serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 1000, 1));
        serverPlayer.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 200, 3));

        // 避免 NullPointerException：添加严格的空值检查
        MinecraftServer server = world.getServer();
        if (server == null) return;

        ServerWorld overworld = server.getOverworld();
        if (overworld == null) return;

        ServerWorld targetWorld = world;
        Vec3d finalPos = null;
        // 1. 尝试上一次死亡点
        if (serverPlayer.getLastDeathPos().isPresent()) {
            var deathPos = serverPlayer.getLastDeathPos().get();
            ServerWorld deathWorld = server.getWorld(deathPos.dimension());
            if (deathWorld != null) {
                BlockPos dPos = deathPos.pos();
                deathWorld.getChunk(dPos);

                if (deathWorld.getDimension().hasCeiling()) {
                    finalPos = new Vec3d(dPos.getX() + 0.5, dPos.getY() + 0.1, dPos.getZ() + 0.5);
                } else {
                    BlockPos safePos = deathWorld.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, dPos);
                    finalPos = new Vec3d(safePos.getX() + 0.5, safePos.getY() + 0.1, safePos.getZ() + 0.5);
                }
                targetWorld = deathWorld;
            }
        }

        // 2. 尝试床/重生锚 (获取玩家个人设置的重生坐标与维度)
        if (finalPos == null) {
            // 修复1: 获取 Respawn 对象，而不是直接 BlockPos
            ServerPlayerEntity.Respawn respawn = serverPlayer.getRespawn();
            if (respawn != null) {
                // 从 Respawn 对象中取出维度键和坐标
                RegistryKey<World> dimension = respawn.respawnData().getDimension();
                BlockPos spawnPos = respawn.respawnData().getPos();
                if (dimension != null && spawnPos != null) {
                    // 修复2: 通过维度键获取对应的 ServerWorld
                    ServerWorld spawnWorld = server.getWorld(dimension);
                    if (spawnWorld != null) {
                        spawnWorld.getChunk(spawnPos); // 确保区块加载
                        BlockState state = spawnWorld.getBlockState(spawnPos);

                        boolean isValidBed = state.getBlock() instanceof BedBlock
                                && !state.get(BedBlock.OCCUPIED);
                        boolean isValidAnchor = state.getBlock() instanceof RespawnAnchorBlock
                                && state.get(RespawnAnchorBlock.CHARGES) > 0;

                        if (isValidBed || isValidAnchor) {
                            targetWorld = spawnWorld;
                            finalPos = new Vec3d(spawnPos.getX() + 0.5,
                                    spawnPos.getY() + 0.1,
                                    spawnPos.getZ() + 0.5);
                        }
                    }
                }
            }
        }

        // 3. 世界出生点 (利用你贴出的方法自动寻找安全位置作为托底)
        if (finalPos == null) {
            targetWorld = overworld;
            // 传入目标世界与基础出生点坐标进行计算
            BlockPos safePos = serverPlayer.getWorldSpawnPos(targetWorld, targetWorld.getSpawnPoint().getPos());
            finalPos = new Vec3d(safePos.getX() + 0.5, safePos.getY() + 0.1, safePos.getZ() + 0.5);
        }

        TeleportTarget target = new TeleportTarget(
                targetWorld,
                finalPos,
                Vec3d.ZERO,
                serverPlayer.getYaw(),
                serverPlayer.getPitch(),
                (ent) -> {}
        );

        serverPlayer.teleportTo(target);

        cir.setReturnValue(false);
    }

    @Inject(method = "dropLoot", at = @At("HEAD"), cancellable = true)
    private void patchforredstone$replaceWardenLoot(ServerWorld world, DamageSource damageSource, boolean causedByPlayer, CallbackInfo ci) {
        // 判断当前实体是否为 Warden (监守者)
        if ((Object) this instanceof WardenEntity warden) {

            // 确保在服务端生成物品
            if (!world.isClient()) {
                ItemStack drop = new ItemStack(Items.SCULK_SHRIEKER);

                // 1.21.x 设置发光/附魔效果的新写法
                drop.set(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);

                // 在 Warden 死亡位置生成掉落物实体
                ItemEntity itemEntity = new ItemEntity(world, warden.getX(), warden.getY(), warden.getZ(), drop);
                world.spawnEntity(itemEntity);
            }

            // 取消原本的掉落逻辑
            ci.cancel();
        }
    }
}
