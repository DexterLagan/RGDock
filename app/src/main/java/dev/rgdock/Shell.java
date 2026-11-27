package dev.rgdock;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

final class Shell {
    static String run(String... args) throws Exception {
        Process p = new ProcessBuilder(args).redirectErrorStream(true).start();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Thread reader = new Thread(() -> {
            try (InputStream in = p.getInputStream()) { in.transferTo(out); } catch (Exception ignored) {}
        }, "command-output");
        reader.setDaemon(true); reader.start();
        if (!p.waitFor(4, TimeUnit.SECONDS)) { p.destroyForcibly(); throw new IllegalStateException("Android command timed out"); }
        reader.join(500);
        String text = out.toString(StandardCharsets.UTF_8);
        if (p.exitValue() != 0 || text.contains("SecurityException") || text.contains("Error:"))
            throw new IllegalStateException(text.trim().isEmpty() ? "Android rejected the command" : text.trim());
        return text.trim();
    }
    static void size(String value) throws Exception {
        SafetyPolicy.validateOverride(value);
        run("wm", "size", value);
    }
    static String quote(String s) { return "'" + s.replace("'", "'\\''") + "'"; }
}
