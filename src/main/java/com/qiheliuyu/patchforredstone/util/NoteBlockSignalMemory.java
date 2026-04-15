package com.qiheliuyu.patchforredstone.util;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// 相当于附魔台 BlockEntity里的 patch_for_redstone$lastCompareSignal
public class NoteBlockSignalMemory {

    // 用一个 Map 记录每个坐标上音符盒上一次的输出信号 (高16位存比较模式，低16位存减法模式)
    private static final Map<BlockPos, Integer> lastSignals = new ConcurrentHashMap<>();

    // 每次音符盒被更新时，调用此方法进行比对
    public static void checkAndRefresh(World world, BlockPos pos, BlockState state, Block block) {
        if (world.isClient() || !(block instanceof MultiModeSignalProvider provider)) {
            return;
        }

        // 1. 获取当前最新应该输出的信号
        int currentCompare = provider.patch_for_redstone$getSignalForMode(state, world, pos, ComparatorMode.COMPARE);
        int currentSubtract = provider.patch_for_redstone$getSignalForMode(state, world, pos, ComparatorMode.SUBTRACT);

        // 打包成一个数字方便存储
        int currentCombined = (currentCompare << 16) | currentSubtract;

        // 2. 取出上次记录的信号
        int lastCombined = lastSignals.getOrDefault(pos, -1);

        // 3. 【核心复刻逻辑】：如果现在的信号和之前存的不一样！
        if (currentCombined != lastCombined) {
            // 更新记忆
            lastSignals.put(pos, currentCombined);

            // 拿着鞭子强行触发红石更新指令！
            world.updateComparators(pos, block);
        }
    }

    // 【为紫水晶共振新增的辅助方法】：获取当前减法模式的信号强度作为频率
    public static int getResonanceFrequency(World world, BlockPos pos, BlockState state, Block block) {
        if (block instanceof MultiModeSignalProvider provider) {
            // 将 COMPARE 改为 SUBTRACT ！获取减法模式的值作为共振频率返回
            return provider.patch_for_redstone$getSignalForMode(state, world, pos, net.minecraft.block.enums.ComparatorMode.SUBTRACT);
        }
        return 0;
    }

    // 当音符盒被破坏时，打扫清理内存
    public static void remove(BlockPos pos) {
        lastSignals.remove(pos);
    }
}
