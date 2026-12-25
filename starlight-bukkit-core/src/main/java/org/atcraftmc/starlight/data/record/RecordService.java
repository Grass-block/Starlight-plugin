package org.atcraftmc.starlight.data.record;

import com.google.gson.Gson;
import me.gb2022.gluon.service.ApplicationService;
import me.gb2022.gluon.service.Service;
import me.gb2022.gluon.service.ServiceHolder;
import me.gb2022.gluon.service.ServiceInject;
import org.atcraftmc.starlight.data.record.registry.RecordData;
import org.atcraftmc.starlight.data.record.registry.RecordObjectEncoder;
import org.iq80.leveldb.CompressionType;
import org.iq80.leveldb.DB;
import org.iq80.leveldb.Options;
import org.iq80.leveldb.ReadOptions;
import org.iq80.leveldb.impl.Iq80DBFactory;
import org.starfishlab.starlight.config.FilePath;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;

@ApplicationService(id = "record", impl = RecordService.ServiceImplementation.class)
public interface RecordService extends Service {
    @ServiceInject
    ServiceHolder<RecordService> INSTANCE = new ServiceHolder<>();

    static RecordService create() {
        return new ServiceImplementation();
    }

    static RecordEntry create(String id, String[] recordFormat) {
        RecordEntry entry = INSTANCE.get().createEntry(id, recordFormat);
        entry.open();
        return entry;
    }


    static void record(RecordData data) {
        INSTANCE.get().writeRecord(data);
    }

    static void registerHeader(String id, String... fieldNames) {
        INSTANCE.get().registerEntryHeader(id, fieldNames);
    }

    void registerEntryHeader(String id, String... fieldNames);

    void writeRecord(RecordData data);

    /** Exports records for the given ID and returns the path of the CSV file. */
    Path exportCsv(String id) throws IOException;

    /** Deletes records for the given ID strictly before the epoch millisecond cutoff and returns the count. */
    long purge(String id, long beforeTimestamp) throws IOException;

    /** Deletes records across all IDs strictly before the epoch millisecond cutoff and returns the count. */
    long purge(long beforeTimestamp) throws IOException;

    RecordEntry createEntry(String id, String[] recordFormat);

    void save();

    final class ServiceImplementation implements RecordService {
        private static final Gson GSON = new Gson();
        private static final String ENTRY_PREFIX = "entry:";
        private static final Pattern ENTRY_KEY = Pattern.compile(ENTRY_PREFIX + "(.*):(-?[0-9]+)(?::\\+[0-9]+)?", Pattern.DOTALL);
        private static final Pattern INVALID_FILE_NAME = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");
        private static final DateTimeFormatter EXPORT_TIME = DateTimeFormatter
                .ofPattern("uuuu-MM-dd-HH-mm-ss-SSS", Locale.ROOT).withZone(ZoneOffset.UTC);
        private static final int PURGE_BATCH_SIZE = 1024;

        private final HashMap<String, RecordEntry> entries = new HashMap<>();
        private DB database;

        @Override
        public synchronized void enable() throws IOException {
            var directory = Path.of(FilePath.slDataFolder(), "record");
            Files.createDirectories(directory);
            var options = new Options().createIfMissing(true).compressionType(CompressionType.NONE);
            this.database = Iq80DBFactory.factory.open(directory.toFile(), options);
        }

        @Override
        public synchronized void disable() throws IOException {
            try {
                for (RecordEntry entry : this.entries.values()) {
                    entry.close();
                }
            } finally {
                if (this.database != null) {
                    var db = this.database;
                    this.database = null;
                    db.close();
                }
            }
        }

        @Override
        public synchronized void registerEntryHeader(String id, String... fieldNames) {
            registerHeader(requireDatabase(), id, fieldNames);
        }

        @Override
        public synchronized void writeRecord(RecordData data) {
            var db = requireDatabase();
            var values = RecordObjectEncoder.encode(data);
            var fieldNames = data.fieldNames();

            if (fieldNames == null) {
                fieldNames = readHeader(db, headerKey(data.id()));
                if (fieldNames == null) {
                    throw new IllegalStateException("No record header registered for " + data.id());
                }
            } else {
                registerHeader(db, data.id(), fieldNames);
            }

            if (fieldNames.length != values.length) {
                throw new IllegalArgumentException("Record field count does not match the header for " + data.id());
            }

            var baseKey = entryPrefix(data.id()) + data.timestamp();
            var key = baseKey.getBytes(UTF_8);
            for (var duplicate = 1; db.get(key) != null; duplicate++) {
                key = (baseKey + ":+" + duplicate).getBytes(UTF_8);
            }

            db.put(key, GSON.toJson(values).getBytes(UTF_8));
        }

        @Override
        public synchronized Path exportCsv(String id) throws IOException {
            var db = requireDatabase();
            var fieldNames = readHeader(db, headerKey(id));
            if (fieldNames == null) {
                throw new IllegalArgumentException("No record header registered for " + id);
            }

            var directory = Path.of(FilePath.slDataFolder(), "exports");
            Files.createDirectories(directory);
            var temporary = Files.createTempFile(directory, ".record-", ".tmp");
            try {
                var prefix = entryPrefix(id);
                try (var writer = Files.newBufferedWriter(temporary, UTF_8);
                     var iterator = db.iterator(new ReadOptions().fillCache(false))) {
                    writeCsvRow(writer, fieldNames);
                    iterator.seek(prefix.getBytes(UTF_8));
                    while (iterator.hasNext()) {
                        var entry = iterator.next();
                        var key = new String(entry.getKey(), UTF_8);
                        if (!key.startsWith(prefix)) {
                            break;
                        }
                        if (!parseEntryKey(key).id().equals(id)) {
                            continue;
                        }

                        var values = GSON.fromJson(new String(entry.getValue(), UTF_8), String[].class);
                        if (values == null || values.length != fieldNames.length) {
                            throw new IOException("Record field count does not match the header for " + key);
                        }
                        writeCsvRow(writer, values);
                    }
                }
                return publishExport(directory, temporary, id);
            } finally {
                Files.deleteIfExists(temporary);
            }
        }

        @Override
        public synchronized long purge(String id, long beforeTimestamp) throws IOException {
            return purgeEntries(Objects.requireNonNull(id, "record id"), beforeTimestamp);
        }

        @Override
        public synchronized long purge(long beforeTimestamp) throws IOException {
            return purgeEntries(null, beforeTimestamp);
        }

        private long purgeEntries(String id, long beforeTimestamp) throws IOException {
            var db = requireDatabase();
            var prefix = id == null ? ENTRY_PREFIX : entryPrefix(id);
            var removed = 0L;
            try (var iterator = db.iterator(new ReadOptions().fillCache(false))) {
                iterator.seek(prefix.getBytes(UTF_8));
                var inRange = true;
                while (inRange && iterator.hasNext()) {
                    try (var batch = db.createWriteBatch()) {
                        var count = 0;
                        while (count < PURGE_BATCH_SIZE && iterator.hasNext()) {
                            var bytes = iterator.next().getKey();
                            var key = new String(bytes, UTF_8);
                            if (!key.startsWith(prefix)) {
                                inRange = false;
                                break;
                            }

                            var entry = parseEntryKey(key);
                            if ((id == null || entry.id().equals(id)) && entry.timestamp() < beforeTimestamp) {
                                batch.delete(bytes);
                                count++;
                            }
                        }
                        if (count != 0) {
                            db.write(batch);
                            removed += count;
                        }
                    }
                }
            }
            return removed;
        }

        private static String entryPrefix(String id) {
            return ENTRY_PREFIX + id + ":";
        }

        private static StoredEntryKey parseEntryKey(String key) throws IOException {
            var matcher = ENTRY_KEY.matcher(key);
            if (!matcher.matches()) {
                throw new IOException("Invalid record key " + key);
            }
            try {
                return new StoredEntryKey(matcher.group(1), Long.parseLong(matcher.group(2)));
            } catch (NumberFormatException exception) {
                throw new IOException("Invalid timestamp in record key " + key, exception);
            }
        }

        private record StoredEntryKey(String id, long timestamp) {
        }

        private static void writeCsvRow(BufferedWriter writer, String[] fields) throws IOException {
            for (var i = 0; i < fields.length; i++) {
                if (i != 0) {
                    writer.write(',');
                }
                var field = fields[i];
                if (field == null) {
                    continue;
                }
                if (field.indexOf(',') >= 0 || field.indexOf('"') >= 0 || field.indexOf('\r') >= 0 || field.indexOf('\n') >= 0) {
                    writer.write('"');
                    writer.write(field.replace("\"", "\"\""));
                    writer.write('"');
                } else {
                    writer.write(field);
                }
            }
            writer.write("\r\n");
        }

        private static Path publishExport(Path directory, Path temporary, String id) throws IOException {
            var fileName = INVALID_FILE_NAME.matcher(id).replaceAll("_");
            for (var time = Instant.now(); ; time = time.plusMillis(1)) {
                var target = directory.resolve(fileName + "_" + EXPORT_TIME.format(time) + ".csv");
                try {
                    return Files.move(temporary, target);
                } catch (FileAlreadyExistsException ignored) {
                    // Try the next timestamp without replacing an existing export.
                }
            }
        }

        private DB requireDatabase() {
            if (this.database == null) {
                throw new IllegalStateException("Record service is not enabled");
            }
            return this.database;
        }

        private static byte[] headerKey(String id) {
            return ("header:" + Objects.requireNonNull(id, "record id")).getBytes(UTF_8);
        }

        private static String[] readHeader(DB db, byte[] key) {
            var stored = db.get(key);
            return stored == null ? null : GSON.fromJson(new String(stored, UTF_8), String[].class);
        }

        private static void registerHeader(DB db, String id, String[] fieldNames) {
            for (var fieldName : fieldNames) {
                Objects.requireNonNull(fieldName, "record field name");
            }
            var key = headerKey(id);
            var existing = readHeader(db, key);
            if (existing == null) {
                db.put(key, GSON.toJson(fieldNames).getBytes(UTF_8));
            } else if (!Arrays.equals(existing, fieldNames)) {
                throw new IllegalArgumentException("Record header does not match the stored format for " + id);
            }
        }

        @Override
        public RecordEntry createEntry(String id, String[] recordFormat) {
            if (this.entries.containsKey(id)) {
                return this.entries.get(id);
            }
            RecordEntry entry = new SimpleRecordEntry(id, recordFormat);
            this.entries.put(id, entry);
            return entry;
        }

        @Override
        public void save() {
            for (RecordEntry entry : this.entries.values()) {
                entry.close();
            }
        }
    }
}
