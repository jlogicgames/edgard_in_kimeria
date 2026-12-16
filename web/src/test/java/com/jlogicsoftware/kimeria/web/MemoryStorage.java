package com.jlogicsoftware.kimeria.web;

import org.teavm.jso.browser.Storage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/** Answers like {@code localStorage}: removing a key moves the ones after it. It can refuse or cut off a write. */
final class MemoryStorage extends Storage {
    final Map<String, String> items = new LinkedHashMap<>();
    /** How many more values may be written before every write fails; negative for no limit. */
    int writesLeft = -1;

    @Override public int getLength() { return items.size(); }
    @Override public String key(int index) { return index < items.size() ? new ArrayList<>(items.keySet()).get(index) : null; }
    @Override public String getItem(String key) { return items.get(key); }
    @Override public void setItem(String key, String value) {
        if (writesLeft == 0) throw new IllegalStateException("refused");
        if (writesLeft > 0) writesLeft--;
        items.put(key, value);
    }
    @Override public void removeItem(String key) { items.remove(key); }
    @Override public void clear() { items.clear(); }
}
