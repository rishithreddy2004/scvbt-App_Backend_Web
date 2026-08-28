package com.simats.scvbt.models;

public final class NotificationItem {
    public enum Type { VERIFIED, ISSUED, PENDING, AUTHORIZED, CONFIRMED }
    public final Type type;
    public final String title, body, time, group, destination, entityId;
    public boolean read;

    public NotificationItem(Type type, String title, String body, String time,
                            String group, boolean read, String destination) {
        this(type, title, body, time, group, read, destination, "");
    }

    public NotificationItem(Type type, String title, String body, String time,
                            String group, boolean read, String destination, String entityId) {
        this.type = type;
        this.title = title;
        this.body = body;
        this.time = time;
        this.group = group;
        this.read = read;
        this.destination = destination;
        this.entityId = entityId;
    }
}
