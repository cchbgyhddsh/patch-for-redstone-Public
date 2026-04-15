package com.qiheliuyu.patchforredstone.util;

import net.minecraft.util.math.BlockPos;

public class DirectionCalculator {
    /**
     * 计算声源相对于感测体的 12 小时钟方向
     * 北为12，东为3，南为6，西为9
     * @param sensorPos 感测体坐标
     * @param sourcePos 声源坐标
     * @return 1~12 的方向值
     */
    public static int getClockDirection(BlockPos sensorPos, BlockPos sourcePos) {
        double dx = sourcePos.getX() - sensorPos.getX();
        double dz = sourcePos.getZ() - sensorPos.getZ();

        // 垂直方向(如正上方或正下方)差异，水平投影重合，默认返回12(北向)
        if (dx == 0 && dz == 0) {
            return 12;
        }

        // Minecraft中 北是 -Z，东是 +X
        // 我们需要： 北=0度, 东=90度, 南=180度, 西=-90度(或270度)
        double angle = Math.atan2(dx, -dz);
        double degrees = Math.toDegrees(angle);

        // 转化为 0~360 度
        if (degrees < 0) {
            degrees += 360;
        }

        // 每个方向占30度，算出0~12
        int clock = (int) Math.round(degrees / 30.0);

        // 0点(0~15度) 和 12点(345~360度) 都是12点方向
        if (clock == 0 || clock == 12) {
            return 12;
        }

        return clock;
    }
}
