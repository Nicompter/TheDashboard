package de.nicompter.theDashboard.logs;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Liest logs/latest.log mit, so wie "tail -f".
 * <ul>
 *   <li>Eine einzige Quelle: Paper schreibt alles (Server, Plugins, Befehle) in diese Datei.</li>
 *   <li>Die Datei wird pro Durchlauf kurz geöffnet und wieder geschlossen. So blockiert sie unter Windows
 *       nicht die Log-Rotation.</li>
 *   <li>Rotation (neuer Tag, Neustart) wird über Datei-ID bzw. Größe erkannt.</li>
 *   <li>Jede Zeile bekommt eine fortlaufende Nummer. Clients holen nur, was neu ist.</li>
 * </ul>
 */
public final class LogService {
    public static final int MAX_LINES = 2000;
    private static final long INITIAL_TAIL_BYTES = 256 * 1024;
    private static final long POLL_MS = 250;
    private static final int MAX_LINE_BYTES = 16 * 1024;
    private static final Pattern ANSI = Pattern.compile("\u001B\\[[0-9;]*[A-Za-z]");

    public record Line(long id, String text) {}

    public record Snapshot(List<Line> lines, long last, boolean reset) {}

    private final Path file;
    private final Logger log;
    private final Deque<Line> buffer = new ArrayDeque<>();
    private long nextId = 1;

    private volatile boolean running;
    private Thread thread;

    // Zustand des Tailers (nur im Tailer-Thread benutzt)
    private Object fileIdentity;
    private long position = -1;
    private final ByteArrayOutputStream partial = new ByteArrayOutputStream();

    public LogService(Path file, Logger log) {
        this.file = file;
        this.log = log;
    }

    public static Path resolveLogFile(String override, Path serverRoot) {
        if (override != null && !override.isBlank()) return Path.of(override.trim()).toAbsolutePath();
        return serverRoot.resolve("logs").resolve("latest.log").toAbsolutePath();
    }

    public void start() {
        if (running) return;
        running = true;
        thread = new Thread(this::loop, "TheDashboard-LogTail");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
            try {
                thread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            thread = null;
        }
    }

    /**
     * Zeilen nach {@code since}. Ist {@code since} zu alt (aus dem Puffer gefallen) oder unbekannt
     * (z. B. nach Plugin-Neustart), kommt der ganze Puffer mit reset=true.
     */
    public synchronized Snapshot since(long since) {
        long last = nextId - 1;
        long first = buffer.isEmpty() ? nextId : buffer.peekFirst().id();
        boolean reset = since <= 0 || since > last || since < first - 1;
        List<Line> out = new ArrayList<>();
        for (Line l : buffer) {
            if (reset || l.id() > since) out.add(l);
        }
        return new Snapshot(out, last, reset);
    }

    private synchronized void append(String text) {
        if (buffer.size() >= MAX_LINES) buffer.removeFirst();
        buffer.addLast(new Line(nextId++, text));
    }

    private void loop() {
        boolean warned = false;
        while (running) {
            try {
                poll();
                warned = false;
            } catch (NoSuchFileException e) {
                position = -1; // Datei (noch) nicht da, z. B. während der Rotation
            } catch (IOException e) {
                if (!warned) {
                    log.warning("Logdatei kann nicht gelesen werden: " + file + " (" + e.getMessage() + ")");
                    warned = true;
                }
                position = -1;
            }
            try {
                Thread.sleep(POLL_MS);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private void poll() throws IOException {
        BasicFileAttributes attrs = Files.readAttributes(file, BasicFileAttributes.class);
        Object identity = attrs.fileKey() != null ? attrs.fileKey() : attrs.creationTime();
        long size = attrs.size();

        if (position < 0 || !Objects.equals(identity, fileIdentity) || size < position) {
            boolean firstOpen = fileIdentity == null;
            fileIdentity = identity;
            partial.reset();
            // Beim ersten Start nur das Ende lesen; nach einer Rotation die neue Datei komplett
            position = firstOpen ? Math.max(0, size - INITIAL_TAIL_BYTES) : 0;
            if (firstOpen && position > 0) skipToNextLine();
        }
        if (size == position) return;

        try (FileChannel ch = FileChannel.open(file, StandardOpenOption.READ)) {
            ch.position(position);
            ByteBuffer buf = ByteBuffer.allocate(8192);
            int r;
            while ((r = ch.read(buf)) > 0) {
                buf.flip();
                while (buf.hasRemaining()) {
                    byte b = buf.get();
                    if (b == '\n') {
                        emitLine();
                    } else if (partial.size() < MAX_LINE_BYTES) {
                        partial.write(b);
                    }
                }
                buf.clear();
                position += r;
            }
        }
    }

    private void skipToNextLine() throws IOException {
        try (FileChannel ch = FileChannel.open(file, StandardOpenOption.READ)) {
            ch.position(position);
            ByteBuffer one = ByteBuffer.allocate(1);
            while (ch.read(one) > 0) {
                position++;
                if (one.get(0) == '\n') return;
                one.clear();
            }
        }
    }

    private void emitLine() {
        String line = partial.toString(StandardCharsets.UTF_8);
        partial.reset();
        if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
        line = ANSI.matcher(line).replaceAll("");
        if (!line.isEmpty()) append(line);
    }
}
