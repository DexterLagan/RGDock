package dev.rgdock;

import android.os.SystemClock;
import org.json.JSONObject;
import java.io.File;
import java.io.RandomAccessFile;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Cross-process lock + atomic journal. Recovery never depends on the Activity timer. */
final class PreviewJournal {
    interface Action<T> { T run() throws Exception; }
    final File dir;
    interface Restore { void apply(String size) throws Exception; }
    private final java.util.function.LongSupplier clock;
    private final Restore restore;
    PreviewJournal(File dir) { this(dir, SystemClock::elapsedRealtime, Shell::size); }
    PreviewJournal(File dir, java.util.function.LongSupplier clock, Restore restore) { this.dir = dir; this.clock = clock; this.restore = restore; }
    synchronized <T> T locked(Action<T> action) throws Exception {
        try (RandomAccessFile f = new RandomAccessFile(new File(dir, "lock"), "rw");
             FileLock ignored = f.getChannel().lock()) { return action.run(); }
    }
    JSONObject read() throws Exception {
        return new JSONObject(new String(Files.readAllBytes(new File(dir, "state.json").toPath()), StandardCharsets.UTF_8));
    }
    void write(JSONObject data) throws Exception {
        File temp = new File(dir, "state.tmp");
        try (RandomAccessFile f = new RandomAccessFile(temp, "rw")) {
            f.setLength(0); f.write(data.toString().getBytes(StandardCharsets.UTF_8)); f.getFD().sync();
        }
        Files.move(temp.toPath(), new File(dir, "state.json").toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
    boolean revert() throws Exception {
        return locked(() -> {
            JSONObject state = read();
            if (!state.getString("state").equals("pending")) return true;
            restore.apply(state.getString("before"));
            state.put("state", "reverted"); write(state); return true;
        });
    }
    boolean keep(String id) throws Exception {
        return locked(() -> {
            JSONObject state = read();
            if (!state.getString("id").equals(id) || !state.getString("state").equals("pending")) return false;
            if (SafetyPolicy.expired(clock.getAsLong(), state.getLong("deadline"))) return false;
            state.put("state", "kept"); write(state); return true;
        });
    }
    boolean recoverIfExpired() throws Exception {
        return locked(() -> {
            JSONObject state = read();
            if (!state.getString("state").equals("pending")) return true;
            if (!SafetyPolicy.expired(clock.getAsLong(), state.getLong("deadline"))) return false;
            restore.apply(state.getString("before"));
            state.put("state", "reverted"); write(state); return true;
        });
    }
    static void recovery(String path) throws Exception {
        PreviewJournal journal = new PreviewJournal(new File(path));
        new File(path, "ready").createNewFile();
        while (!journal.recoverIfExpired()) Thread.sleep(50);
    }
}
