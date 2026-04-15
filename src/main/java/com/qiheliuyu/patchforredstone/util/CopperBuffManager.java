package com.qiheliuyu.patchforredstone.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.ArrayList;
import java.util.List;

public class CopperBuffManager extends PersistentState {

    private static final int BUFF_DURATION_TICKS = 1000;
    private final Long2LongMap buffedBlocks;

    private record BuffEntry(BlockPos pos, long expireTick) {
        public static final Codec<BuffEntry> CODEC = RecordCodecBuilder.create(instance ->
                instance.group(
                        BlockPos.CODEC.fieldOf("pos").forGetter(BuffEntry::pos),
                        Codec.LONG.fieldOf("expireTick").forGetter(BuffEntry::expireTick)
                ).apply(instance, BuffEntry::new)
        );
    }

    public CopperBuffManager() {
        this.buffedBlocks = new Long2LongOpenHashMap();
        this.buffedBlocks.defaultReturnValue(-1L);
    }

    public CopperBuffManager(List<BuffEntry> deserializedList) {
        this();
        for (BuffEntry entry : deserializedList) {
            this.buffedBlocks.put(entry.pos().asLong(), entry.expireTick());
        }
    }

    private List<BuffEntry> getBuffsForSerialization() {
        List<BuffEntry> list = new ArrayList<>();
        for (Long2LongMap.Entry entry : this.buffedBlocks.long2LongEntrySet()) {
            list.add(new BuffEntry(BlockPos.fromLong(entry.getLongKey()), entry.getLongValue()));
        }
        return list;
    }

    public static final Codec<CopperBuffManager> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    Codec.list(BuffEntry.CODEC)
                            .fieldOf("buffs")
                            .forGetter(CopperBuffManager::getBuffsForSerialization)
            ).apply(instance, CopperBuffManager::new)
    );

    public static final PersistentStateType<CopperBuffManager> TYPE = new PersistentStateType<>(
            "copper_oxidation_buffs",
            CopperBuffManager::new,
            CODEC,
            DataFixTypes.LEVEL
    );

    public void addBuff(BlockPos pos, long currentWorldTime) {
        long posLong = pos.asLong();
        long expireTick = currentWorldTime + BUFF_DURATION_TICKS;
        this.buffedBlocks.put(posLong, expireTick);
        this.markDirty();
    }

    public void removeBuff(BlockPos pos) {
        if (this.buffedBlocks.remove(pos.asLong()) != -1L) {
            this.markDirty();
        }
    }

    public boolean hasBuff(BlockPos pos, long currentWorldTime) {
        long expireTick = this.buffedBlocks.get(pos.asLong());
        return expireTick >= currentWorldTime;
    }

    public void tick(ServerWorld world, long currentWorldTime) {
        if (this.buffedBlocks.isEmpty()) {
            return;
        }

        // 清理过期数据
        boolean hasRemoved = this.buffedBlocks.long2LongEntrySet().removeIf(entry -> entry.getLongValue() < currentWorldTime);
        if (hasRemoved) {
            this.markDirty();
        }

        // 每 20 刻（每 1 秒）处理一次表中的所有方块
        if (currentWorldTime % 20 == 0) {
            for (Long2LongMap.Entry entry : this.buffedBlocks.long2LongEntrySet()) {
                BlockPos pos = BlockPos.fromLong(entry.getLongKey());

                if (world.isChunkLoaded(pos)) {
                    // 1. 扫描相邻合金块，计算概率修正
                    float chanceModifier = 0.0f;
                    for (Direction dir : Direction.values()) {
                        BlockState adjState = world.getBlockState(pos.offset(dir));
                        if (adjState.isOf(Blocks.NETHERITE_BLOCK)) {
                            chanceModifier += 0.20f;
                        } else if (adjState.isOf(Blocks.GOLD_BLOCK)) {
                            chanceModifier += 0.05f;
                        } else if (adjState.isOf(Blocks.IRON_BLOCK)) {
                            chanceModifier -= 0.10f;
                        }
                    }

                    // 2. 将最终概率限制在 0.0 ~ 1.0 之间
                    float secondaryChance = Math.max(0.0f, Math.min(1.0f, chanceModifier));

                    // 3. 概率命中验证
                    if (secondaryChance > 0f && world.getRandom().nextFloat() < secondaryChance) {
                        BlockState state = world.getBlockState(pos);
                        if (state.hasRandomTicks()) {
                            // 调用原版 randomTick，由 OxidizableMixin 强制预氧化通过
                            state.randomTick(world, pos, world.getRandom());
                        }
                    }
                }
            }
        }
    }

    public static CopperBuffManager getServerState(ServerWorld world) {
        return world.getPersistentStateManager().getOrCreate(TYPE);
    }
}