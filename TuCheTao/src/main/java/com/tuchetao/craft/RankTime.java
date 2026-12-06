package com.tuchetao.craft;

public class RankTime {

    private String name;
    private String permission;
    private long seconds;

    public RankTime(String name, String permission, long seconds) {
        this.name = name;
        this.permission = permission;
        this.seconds = Math.max(1L, seconds);
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPermission() { return permission; }
    public void setPermission(String permission) { this.permission = permission; }

    public long getSeconds() { return seconds; }
    public void setSeconds(long seconds) { this.seconds = Math.max(1L, seconds); }
}
