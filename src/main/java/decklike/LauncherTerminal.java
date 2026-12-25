package decklike;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.terminal.ansi.ANSITerminal;
import java.io.BufferedOutputStream;
import java.io.FileDescriptor;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * The terminal on Windows. Java cannot set the console up or read single keys from it, so
 * {@code decklike.exe} does that: it gives the window's size in {@link #SIZE_PROPERTY} and sends the
 * keys through standard input, as UTF-8 and the usual escape sequences. A new window size comes the
 * same way, as {@code 0xFF columns;rows newline}; 0xFF is never part of UTF-8.
 */
final class LauncherTerminal extends ANSITerminal {
    /** Set by the launcher, {@code 100x30}. */
    static final String SIZE_PROPERTY = "decklike.console";

    private final Keys keys;
    private volatile TerminalSize size;

    static boolean available() {
        return System.getProperty(SIZE_PROPERTY) != null;
    }

    LauncherTerminal() {
        this(new Keys(), new FileInputStream(FileDescriptor.in), new BufferedOutputStream(
                new FileOutputStream(FileDescriptor.out), 1 << 16), System.getProperty(SIZE_PROPERTY));
    }

    LauncherTerminal(Keys keys, InputStream launcher, OutputStream console, String size) {
        super(keys, console, StandardCharsets.UTF_8);
        this.keys = keys;
        this.size = parse(size, "x", new TerminalSize(80, 24));
        Thread reader = new Thread(() -> read(launcher), "keys");
        reader.setDaemon(true);
        reader.start();
    }

    @Override
    protected TerminalSize findTerminalSize() {
        return size;
    }

    private void read(InputStream launcher) {
        byte[] block = new byte[4096];
        StringBuilder newSize = null;
        try {
            for (int n; (n = launcher.read(block)) >= 0;) {
                byte[] typed = new byte[n];
                int count = 0;
                for (int i = 0; i < n; i++) {
                    if (block[i] == (byte) 0xFF) {
                        newSize = new StringBuilder();
                    } else if (newSize == null) {
                        // Enter; a Unix terminal makes the same change
                        typed[count++] = block[i] == '\r' ? (byte) '\n' : block[i];
                    } else if (block[i] != '\n') {
                        newSize.append((char) block[i]);
                    } else {
                        size = parse(newSize.toString(), ";", size);
                        newSize = null;
                        onResized(size);
                    }
                }
                keys.add(typed, count);
            }
        } catch (IOException e) {
            // the launcher is gone, and the console with it
        }
        keys.end();
    }

    private static TerminalSize parse(String text, String separator, TerminalSize otherwise) {
        String[] parts = text.split(separator);
        try {
            return new TerminalSize(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
        } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
            return otherwise;
        }
    }

    /** What was typed and not read yet. */
    static final class Keys extends InputStream {
        private byte[] waiting = new byte[0];
        private int next;
        private boolean ended;

        synchronized void add(byte[] typed, int count) {
            byte[] all = new byte[waiting.length - next + count];
            System.arraycopy(waiting, next, all, 0, waiting.length - next);
            System.arraycopy(typed, 0, all, waiting.length - next, count);
            waiting = all;
            next = 0;
            notifyAll();
        }

        synchronized void end() {
            ended = true;
            notifyAll();
        }

        @Override
        public synchronized int available() {
            return waiting.length - next;
        }

        @Override
        public synchronized int read() throws IOException {
            try {
                while (available() == 0) {
                    if (ended) {
                        return -1;
                    }
                    wait();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new java.io.InterruptedIOException();
            }
            return waiting[next++] & 0xFF;
        }

        @Override
        public synchronized int read(byte[] target, int offset, int length) throws IOException {
            if (length == 0) {
                return 0;
            }
            int first = read();
            if (first < 0) {
                return -1;
            }
            target[offset] = (byte) first;
            int more = Math.min(length - 1, available());
            System.arraycopy(waiting, next, target, offset + 1, more);
            next += more;
            return more + 1;
        }
    }
}
