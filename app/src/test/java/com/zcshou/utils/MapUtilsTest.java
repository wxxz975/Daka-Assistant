package com.zcshou.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * MapUtils 坐标转换单元测试。
 * 使用北京天安门 WGS84 坐标作为基准，验证正向/反向转换误差在 5m 以内。
 */
public class MapUtilsTest {

    private static final double TOLERANCE_DEG = 0.00005; // 约 5m 误差容差

    // 天安门广场 WGS84 参考坐标
    private static final double WGS84_LNG = 116.3912757;
    private static final double WGS84_LAT = 39.9074174;

    @Test
    public void wgs2bd09_isReasonable() {
        double[] bd09 = MapUtils.wgs2bd09(WGS84_LNG, WGS84_LAT);
        // BD09 相对 WGS84 存在系统偏移，结果应在合理范围内
        assertEquals("BD09 经度偏移异常", WGS84_LNG, bd09[0], 0.05);
        assertEquals("BD09 纬度偏移异常", WGS84_LAT, bd09[1], 0.05);
    }

    @Test
    public void bd2wgs_roundtrip_accuracy() {
        // WGS84 -> BD09 -> WGS84，往返误差应 <= TOLERANCE_DEG
        double[] bd09   = MapUtils.wgs2bd09(WGS84_LNG, WGS84_LAT);
        double[] result = MapUtils.bd2wgs(bd09[0], bd09[1]);

        assertEquals("往返转换经度误差超出 5m", WGS84_LNG, result[0], TOLERANCE_DEG);
        assertEquals("往返转换纬度误差超出 5m", WGS84_LAT, result[1], TOLERANCE_DEG);
    }

    @Test
    public void bd09togcj02_isReasonable() {
        double[] bd09  = MapUtils.wgs2bd09(WGS84_LNG, WGS84_LAT);
        double[] gcj02 = MapUtils.bd09togcj02(bd09[0], bd09[1]);
        // GCJ02 与 BD09 的偏差固定在约 0.0065 经度 / 0.006 纬度左右
        assertTrue("GCJ02 经度应小于 BD09", gcj02[0] < bd09[0]);
        assertTrue("GCJ02 纬度应小于 BD09", gcj02[1] < bd09[1]);
    }

    @Test
    public void gcj02towgs84_roundtrip() {
        double[] gcj02  = MapUtils.bd09togcj02(
                MapUtils.wgs2bd09(WGS84_LNG, WGS84_LAT)[0],
                MapUtils.wgs2bd09(WGS84_LNG, WGS84_LAT)[1]);
        double[] result = MapUtils.gcj02towgs84(gcj02[0], gcj02[1]);

        assertEquals("GCJ02->WGS84 经度误差超出 5m", WGS84_LNG, result[0], TOLERANCE_DEG);
        assertEquals("GCJ02->WGS84 纬度误差超出 5m", WGS84_LAT, result[1], TOLERANCE_DEG);
    }
}
