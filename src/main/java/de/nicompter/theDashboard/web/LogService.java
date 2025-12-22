package de.nicompter.theDashboard.web;

import de.nicompter.theDashboard.TheDashboard;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Deque;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

@SuppressWarnings("BusyWait")
public class LogService {
    private final TheDashboard plugin;
    private final Deque<String> logBuffer = new ArrayDeque<>();
    private Handler logHandler;
    private Logger rootLogger;
    private Logger bukkitLogger;
    private PrintStream originalOut;
    private PrintStream originalErr;
    private PrintStream teeOut;
    private PrintStream teeErr;
    private String lastLogLine = null;
    private static final int MAX_LOG_LINES = 2000;
    private Thread logTailThread;
    private volatile boolean logTailRunning;
    private java.io.File logFile;

    public LogService(TheDashboard plugin) {
        this.plugin = plugin;
    }

    public void start() {
        attachLogHandler();
        startConsoleTee();
        startLogFileTail();
    }

    public void stop() {
        try {
            stopLogFileTail();
            stopConsoleTee();
            detachLogHandler();
        } catch (Exception ignored) {}
    }

    public List<String> getLogLinesSnapshot() {
        synchronized (logBuffer) {
            return new java.util.ArrayList<>(logBuffer);
        }
    }

    private void attachLogHandler() {
        if (logHandler != null) return;
        logHandler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                String msg = formatRecord(record);
                appendLogLine(msg);
            }
            @Override public void flush() { }
            @Override public void close() { }
        };
        rootLogger = Logger.getLogger("");
        bukkitLogger = plugin.getLogger();
        try { if (rootLogger != null) rootLogger.addHandler(logHandler); } catch (Exception ignored) {}
        try { if (bukkitLogger != null) bukkitLogger.addHandler(logHandler); } catch (Exception ignored) {}
    }

    private void detachLogHandler() {
        if (logHandler != null) {
            try { if (rootLogger != null) rootLogger.removeHandler(logHandler); } catch (Exception ignored) {}
            try { if (bukkitLogger != null) bukkitLogger.removeHandler(logHandler); } catch (Exception ignored) {}
            logHandler = null;
        }
    }

    private void appendLogLine(String msg) {
        if (msg == null) return;
        if (msg.equals(lastLogLine)) return;
        synchronized (logBuffer) {
            if (logBuffer.size() >= MAX_LOG_LINES) logBuffer.removeFirst();
            logBuffer.addLast(msg);
        }
        lastLogLine = msg;
    }

    private void startConsoleTee() {
        try {
            if (originalOut == null) originalOut = System.out;
            if (originalErr == null) originalErr = System.err;
            if (teeOut == null) {
                teeOut = new PrintStream(new TeeOutputStream(originalOut, this::appendRawLine), true, StandardCharsets.UTF_8);
                System.setOut(teeOut);
            }
            if (teeErr == null) {
                teeErr = new PrintStream(new TeeOutputStream(originalErr, this::appendRawLine), true, StandardCharsets.UTF_8);
                System.setErr(teeErr);
            }
        } catch (Exception ignored) {}
    }

    private void stopConsoleTee() {
        try {
            if (originalOut != null) System.setOut(originalOut);
            if (originalErr != null) System.setErr(originalErr);
        } catch (Exception ignored) {}
        teeOut = null; teeErr = null;
    }

    private void appendRawLine(String line) {
        if (line == null) return;
        String out = line;
        if (!hasLeadingTimestamp(out)) {
            String time = new java.text.SimpleDateFormat("HH:mm:ss").format(new java.util.Date());
            out = "[" + time + "] " + out;
        }
        appendLogLine(out);
    }

    private boolean hasLeadingTimestamp(String s) {
        if (s == null || s.length() < 10) return false;
        if (s.charAt(0) != '[' || s.charAt(9) != ']') return false;
        if (s.charAt(3) != ':' || s.charAt(6) != ':') return false;
        return Character.isDigit(s.charAt(1)) && Character.isDigit(s.charAt(2))
                && Character.isDigit(s.charAt(4)) && Character.isDigit(s.charAt(5))
                && Character.isDigit(s.charAt(7)) && Character.isDigit(s.charAt(8));
    }

    private void startLogFileTail() {
        if (logTailThread != null && logTailThread.isAlive()) return;
        logFile = resolveLatestLogFile();
        logTailRunning = true;
        logTailThread = new Thread(() -> {
            java.io.RandomAccessFile raf = null;
            long pointer = 0L;
            StringBuilder partial = new StringBuilder();
            while (logTailRunning) {
                try {
                    if (raf == null) {
                        if (!logFile.exists()) { Thread.sleep(1000); logFile = resolveLatestLogFile(); continue; }
                        raf = new java.io.RandomAccessFile(logFile, "r");
                        pointer = 0L;
                    }
                    long len = raf.length();
                    if (len < pointer) {
                        try { raf.close(); } catch (Exception ignore) {}
                        raf = null; pointer = 0L; partial.setLength(0);
                        continue;
                    }
                    if (len > pointer) {
                        raf.seek(pointer);
                        long remaining = len - pointer;
                        byte[] buf = new byte[(int)Math.min(8192, remaining)];
                        int read;
                        while ((read = raf.read(buf)) > 0) {
                            String chunk = new String(buf, 0, read, StandardCharsets.UTF_8);
                            partial.append(chunk);
                            int idx;
                            while ((idx = indexOfNewline(partial)) >= 0) {
                                String linePart = partial.substring(0, idx);
                                if (!linePart.isEmpty() && linePart.charAt(linePart.length()-1) == '\r') {
                                    linePart = linePart.substring(0, linePart.length()-1);
                                }
                                appendRawLine(linePart);
                                partial.delete(0, idx + 1);
                            }
                            pointer += read;
                            remaining = len - pointer;
                            if (remaining <= 0) break;
                            if (buf.length > remaining) buf = new byte[(int)remaining];
                        }
                    }
                    Thread.sleep(500);
                } catch (Exception ex) {
                    try { if (raf != null) { raf.close(); } } catch (Exception ignore) {}
                    raf = null;
                    try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
                }
            }
            try { if (raf != null) raf.close(); } catch (Exception ignore) {}
        }, "TheDashboard-LogTailer");
        logTailThread.setDaemon(true);
        logTailThread.start();
    }

    private void stopLogFileTail() {
        logTailRunning = false;
        if (logTailThread != null) {
            try { logTailThread.join(1500); } catch (InterruptedException ignored) {}
            logTailThread = null;
        }
    }

    private java.io.File resolveLatestLogFile() {
        try {
            String cfg = plugin.getConfig().getString("webserver.logFile", null);
            if (cfg != null && !cfg.trim().isEmpty()) {
                java.io.File f = new java.io.File(cfg.trim());
                if (f.exists() && f.isFile()) return f;
            }
        } catch (Exception ignored) {}

        java.io.File candidate1 = new java.io.File(new java.io.File("").getAbsoluteFile(), "logs/latest.log");
        if (candidate1.exists()) return candidate1;
        java.io.File base = Bukkit.getWorldContainer();
        java.io.File candidate2 = new java.io.File(new java.io.File(base, "logs"), "latest.log");
        if (candidate2.exists()) return candidate2;
        java.io.File pluginDir = plugin.getDataFolder();
        java.io.File pluginsDir = pluginDir.getParentFile();
        if (pluginsDir != null) {
            java.io.File serverRoot = pluginsDir.getParentFile();
            if (serverRoot != null) {
                java.io.File candidate3 = new java.io.File(new java.io.File(serverRoot, "logs"), "latest.log");
                if (candidate3.exists()) return candidate3;
            }
        }
        return candidate1;
    }

    private static int indexOfNewline(StringBuilder sb) {
        for (int i = 0; i < sb.length(); i++) {
            char c = sb.charAt(i);
            if (c == '\n') return i;
        }
        return -1;
    }

    private String formatRecord(LogRecord r) {
        String level = r.getLevel() != null ? r.getLevel().getName() : "INFO";
        String msg = r.getMessage() != null ? r.getMessage() : "";
        Throwable t = r.getThrown();
        if (t != null) {
            msg = msg + " | " + t;
        }
        String time = new java.text.SimpleDateFormat("HH:mm:ss").format(new Date(r.getMillis()));
        return "[" + time + "] [" + level + "] " + msg;
    }

    private static class TeeOutputStream extends OutputStream {
        private final OutputStream delegate;
        private final java.util.function.Consumer<String> lineConsumer;
        private final StringBuilder buffer = new StringBuilder();
        TeeOutputStream(OutputStream delegate, java.util.function.Consumer<String> lineConsumer) {
            this.delegate = delegate; this.lineConsumer = lineConsumer;
        }
        @Override public synchronized void write(int b) throws IOException {
            delegate.write(b);
            processByte(b);
        }
        @Override public synchronized void write(byte @NotNull [] b, int off, int len) throws IOException {
            delegate.write(b, off, len);
            for (int i = off; i < off + len; i++) processByte(b[i]);
        }
        private void processByte(int by) {
            char c = (char)(by & 0xFF);
            if (c == '\n') { flushBufferAsLine(); }
            else if (c != '\r') { buffer.append(c); }
        }
        @Override public void flush() throws IOException { delegate.flush(); }
        @Override public void close() throws IOException { delegate.close(); }
        private void flushBufferAsLine() {
            if (buffer.isEmpty()) { lineConsumer.accept(""); return; }
            String line = buffer.toString();
            buffer.setLength(0);
            lineConsumer.accept(line);
        }
    }
}
