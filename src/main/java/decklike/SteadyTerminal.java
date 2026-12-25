package decklike;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.terminal.ansi.UnixTerminal;
import java.io.IOException;
import java.nio.charset.Charset;

/**
 * The terminal on Linux and macOS: Lanterna's own, but nothing is drawn while it measures the
 * window. It does that with the cursor in the far corner, on the thread that hears of a new size;
 * what the game drew at that moment landed in the corner and scrolled the whole screen up.
 */
final class SteadyTerminal extends UnixTerminal {
    SteadyTerminal() throws IOException {
        super(System.in, System.out, Charset.defaultCharset(), CtrlCBehaviour.CTRL_C_KILLS_APPLICATION);
    }

    @Override
    protected TerminalSize findTerminalSize() throws IOException {
        synchronized (System.out) { // Lanterna holds this for each piece it writes
            return super.findTerminalSize();
        }
    }
}
