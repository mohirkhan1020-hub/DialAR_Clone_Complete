package com.dialar.clone.data.model;

public class CallLogItem {
    public final String number;
    public final String cachedName;
    public final int type;
    public final long date;
    public final long duration;

    public CallLogItem(String number, String cachedName, int type, long date, long duration) {
        this.number = number;
        this.cachedName = cachedName;
        this.type = type;
        this.date = date;
        this.duration = duration;
    }
}
