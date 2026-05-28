package com.zcshou.model;

/**
 * 统一坐标模型，携带坐标系标记，避免 BD09/WGS84 混用导致的隐性 bug。
 */
public final class Coordinate {

    public enum Type {
        WGS84,   // GPS 标准坐标系，用于位置注入
        BD09     // 百度地图坐标系，用于地图展示
    }

    private final double longitude;
    private final double latitude;
    private final double altitude;
    private final Type type;

    public Coordinate(double longitude, double latitude, double altitude, Type type) {
        this.longitude = longitude;
        this.latitude = latitude;
        this.altitude = altitude;
        this.type = type;
    }

    public Coordinate(double longitude, double latitude, Type type) {
        this(longitude, latitude, 0.0, type);
    }

    public double getLongitude() { return longitude; }
    public double getLatitude()  { return latitude; }
    public double getAltitude()  { return altitude; }
    public Type   getType()      { return type; }

    /**
     * 创建一个仅更换坐标系标记的副本，不做坐标转换（转换由 MapUtils 负责）。
     */
    public Coordinate withType(Type newType) {
        return new Coordinate(longitude, latitude, altitude, newType);
    }

    @Override
    public String toString() {
        return "[" + type + " lng=" + longitude + " lat=" + latitude + " alt=" + altitude + "]";
    }
}
