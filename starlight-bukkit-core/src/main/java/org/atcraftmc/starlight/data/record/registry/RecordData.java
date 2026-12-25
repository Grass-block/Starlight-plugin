package org.atcraftmc.starlight.data.record.registry;

import java.util.Arrays;

public final class RecordData {
    private final String id;
    private final long timestamp;
    private final Object[] args;
    private final RecordField<?>[] fields;

    public RecordData(String id, long time, Object... args) {
        this(id, time, null, args);
    }

    RecordData(String id, long time, RecordField<?>[] fields, Object[] args) {
        this.id = id;
        this.timestamp = time;
        this.fields = fields;
        this.args = args;
    }


    public String id() {
        return id;
    }

    public long timestamp() {
        return timestamp;
    }

    public Object[] args() {
        return args;
    }

    public String[] fieldNames() {
        return this.fields == null ? null : Arrays.stream(this.fields).map(RecordField::id).toArray(String[]::new);
    }

    RecordField<?>[] fields() {
        return this.fields;
    }
}
