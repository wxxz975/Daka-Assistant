package com.zcshou.model;

/**
 * 历史定位记录模型，同时持有 WGS84 和 BD09 坐标，
 * 消除从 UI 文本反向解析坐标的脆弱做法。
 */
public final class LocationRecord {

    private final int id;
    private final String name;
    private final Coordinate wgs84;
    private final Coordinate bd09;
    private final long timestamp;

    public LocationRecord(int id, String name, Coordinate wgs84, Coordinate bd09, long timestamp) {
        this.id        = id;
        this.name      = name;
        this.wgs84     = wgs84;
        this.bd09      = bd09;
        this.timestamp = timestamp;
    }

    public int        getId()        { return id; }
    public String     getName()      { return name; }
    public Coordinate getWgs84()     { return wgs84; }
    public Coordinate getBd09()      { return bd09; }
    public long       getTimestamp() { return timestamp; }

    /**
     * 返回一个更换了名称的副本。
     */
    public LocationRecord withName(String newName) {
        return new LocationRecord(id, newName, wgs84, bd09, timestamp);
    }
}
