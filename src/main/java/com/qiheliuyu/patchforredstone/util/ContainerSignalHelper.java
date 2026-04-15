package com.qiheliuyu.patchforredstone.util;

import net.minecraft.inventory.Inventory;
import net.minecraft.block.enums.ComparatorMode;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.math.MathHelper;

public class ContainerSignalHelper {
    public static int calculateSignal(Inventory inventory, ComparatorMode mode) {
        if (inventory == null || inventory.isEmpty()) return 0;

        if (mode == ComparatorMode.COMPARE) {
            // 原版逻辑：基于物品堆叠数量
            return ScreenHandler.calculateComparatorOutput(inventory);
        } else {
            // 减法模式逻辑：信号强度 = ⌊1 + 14 * 有物品的槽位数 / 槽位总数⌋
            int totalSlots = inventory.size();
            int occupiedSlots = 0;
            for (int i = 0; i < totalSlots; i++) {
                if (!inventory.getStack(i).isEmpty()) {
                    occupiedSlots++;
                }
            }
            if (occupiedSlots == 0) return 0;
            float ratio = (float) occupiedSlots / (float) totalSlots;
            return MathHelper.floor(1.0F + ratio * 14.0F);
        }
    }
}
