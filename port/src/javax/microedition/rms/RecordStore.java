package javax.microedition.rms;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;
import java.util.TreeMap;

import port.DataFolder;
import port.Resources;

/**
 * Numbered records, which is how a phone saves data. Each store is one file: the next
 * free number, a count, and then the number, size and bytes of every record.
 *
 * Changes are written when the store is closed. The game replaces a record by adding the
 * new one and deleting the old one, so this way the file always has exactly one of them.
 */
public class RecordStore {
    private final Path file;
    private final TreeMap<Integer, byte[]> records = new TreeMap<>();
    private int nextId = 1;
    private boolean changed;

    private RecordStore(Path file) {
        this.file = file;
    }

    public static RecordStore openRecordStore(String name, boolean create) throws RecordStoreException {
        Path file = fileOf(name);
        RecordStore store = new RecordStore(file);
        if (Files.exists(file)) {
            try {
                store.read(Files.readAllBytes(file));
            } catch (IOException | RuntimeException e) {
                throw new RecordStoreException("Cannot read " + file, e);
            }
        } else if (!create) {
            throw new RecordStoreException("No store " + name);
        }
        return store;
    }

    public static void deleteRecordStore(String name) throws RecordStoreException {
        try {
            if (!Files.deleteIfExists(fileOf(name))) {
                throw new RecordStoreException("No store " + name);
            }
        } catch (IOException e) {
            throw new RecordStoreException("Cannot delete " + name, e);
        }
    }

    private static Path fileOf(String name) {
        return DataFolder.resolve(Resources.savesFolder())
                .resolve(URLEncoder.encode(name, StandardCharsets.UTF_8).replace("*", "%2A") + ".rms");
    }

    private void read(byte[] data) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
        nextId = in.readInt();
        int count = in.readInt();
        for (int i = 0; i < count; i++) {
            int id = in.readInt();
            byte[] record = new byte[in.readInt()];
            in.readFully(record);
            records.put(id, record);
        }
    }

    public synchronized int getNumRecords() {
        return records.size();
    }

    public synchronized int addRecord(byte[] data, int offset, int length) {
        records.put(nextId, Arrays.copyOfRange(data, offset, offset + length));
        changed = true;
        return nextId++;
    }

    public synchronized void deleteRecord(int id) throws RecordStoreException {
        if (records.remove(id) == null) {
            throw new RecordStoreException("No record " + id);
        }
        changed = true;
    }

    public synchronized void closeRecordStore() throws RecordStoreException {
        if (!changed) {
            return;
        }
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeInt(nextId);
            out.writeInt(records.size());
            for (Map.Entry<Integer, byte[]> record : records.entrySet()) {
                out.writeInt(record.getKey());
                out.writeInt(record.getValue().length);
                out.write(record.getValue());
            }
            DataFolder.write(file, bytes.toByteArray());
            changed = false;
        } catch (IOException e) {
            throw new RecordStoreException("Cannot write " + file, e);
        }
    }

    public synchronized RecordEnumeration enumerateRecords(RecordFilter filter, RecordComparator comparator,
            boolean keepUpdated) {
        Iterator<Map.Entry<Integer, byte[]>> entries = new TreeMap<>(records).entrySet().iterator();
        return new RecordEnumeration() {
            @Override
            public boolean hasNextElement() {
                return entries.hasNext();
            }

            @Override
            public byte[] nextRecord() throws RecordStoreException {
                return next().getValue().clone();
            }

            @Override
            public int nextRecordId() throws RecordStoreException {
                return next().getKey();
            }

            private Map.Entry<Integer, byte[]> next() throws RecordStoreException {
                if (!entries.hasNext()) {
                    throw new RecordStoreException("No more records");
                }
                return entries.next();
            }

            @Override
            public void destroy() {
            }
        };
    }
}
