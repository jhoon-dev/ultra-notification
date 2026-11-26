package com.isdow.apps.ultranoti;
import java.util.HashMap;
import java.util.Map;
import java.util.Arrays;
final class NotificationTracker {
    private final Map<String, String[]> contents = new HashMap<>();
    private String[] snapshot(CharSequence... fields) {
        String[] next = new String[fields.length];
        for (int i = 0; i < fields.length; i++) next[i] = fields[i] == null ? null : fields[i].toString();
        return next;
    }
    boolean hasChanged(String key, CharSequence... fields) {
        return !Arrays.equals(contents.get(key), snapshot(fields));
    }
    void record(String key, CharSequence... fields) { contents.put(key, snapshot(fields)); }
    void remove(String key) { contents.remove(key); }
    void clear() { contents.clear(); }
}
