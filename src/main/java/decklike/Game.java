package decklike;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;
import com.googlecode.lanterna.terminal.MouseCaptureMode;
import com.googlecode.lanterna.terminal.Terminal;
import com.googlecode.lanterna.terminal.swing.SwingTerminalFontConfiguration;
import decklike.assets.AssetManager;
import decklike.assets.AudioManager;
import decklike.data.FileUtil;
import decklike.option.GameSettings;
import decklike.render.screen.GameScreen;
import decklike.render.screen.StartScreen;
import decklike.render.screen.WorldScreen;
import decklike.world.World;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;

import java.awt.*;
import java.io.IOException;
import java.util.concurrent.TimeUnit;

public final class Game {
    @MonotonicNonNull private static Game instance;

    @MonotonicNonNull private final Terminal terminal;
    @MonotonicNonNull private final Screen window; //Lanterna screen

    @MonotonicNonNull private final GameSettings settings;
    @MonotonicNonNull private final AssetManager assetManager;
    @MonotonicNonNull private final AudioManager audioManager;
    @MonotonicNonNull private final Thread audioThread;

    public GameScreen currentScreen;

    public World session;

    private long lastUpdateTime;
    private long lastDisplayTime;
    private boolean running;

    private int updateCount = 0;
    private int frameCount = 0;
    private int lastSecond = 0;
    private int fps;
    private int tps;

    public static final long frameTime = 16666666;
    public static final short frameSecond = (short)(1000000000/frameTime);

    public short defaultColumns = 64;
    public short defaultRows = 18;

    public Game() {
        instance = this;

        this.settings = new GameSettings();
        this.assetManager = new AssetManager();
        this.audioManager = new AudioManager();
        this.audioThread = new Thread(audioManager);
        audioThread.start();

        try {
            Font asciiFont = assetManager.getAssetAsFont("font/JuliaMono-Regular-No-Ligatures.ttf");
            SwingTerminalFontConfiguration cfg = new SwingTerminalFontConfiguration(false,
                    SwingTerminalFontConfiguration.BoldMode.NOTHING, asciiFont.deriveFont(asciiFont.getStyle(), settings.textSize));

            if(System.getProperty("os.name").contains("Windows")) {
                terminal =
                        new DefaultTerminalFactory().setTerminalEmulatorFontConfiguration(cfg).setMouseCaptureMode(
                                MouseCaptureMode.CLICK).setInitialTerminalSize(new TerminalSize(defaultColumns, defaultRows)).setTerminalEmulatorTitle(
                                "Decklike").createTerminalEmulator();
            } else {
                terminal =
                        new DefaultTerminalFactory().setTerminalEmulatorFontConfiguration(cfg).setMouseCaptureMode(
                                MouseCaptureMode.CLICK).setInitialTerminalSize(new TerminalSize(defaultColumns, defaultRows)).setTerminalEmulatorTitle(
                                "Decklike").createTerminal();
            }
            window = new TerminalScreen(terminal);

            window.setCursorPosition(null);

            running = true;
            window.startScreen();
            currentScreen = new StartScreen(null, this, window);

            run();
        } catch(IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void run() {
        while(running) {
            try {
                nextGameLoop();
                display();

                //Update FPS/TPS
                int thisSecond = (int)(lastUpdateTime/1000000000);
                if(thisSecond > lastSecond) {
                    fps = frameCount;
                    tps = updateCount;
                    frameCount = 0;
                    updateCount = 0;
                    lastSecond = thisSecond;
                }
                if(fps >= frameSecond-5) {TimeUnit.NANOSECONDS.sleep(100);}

            } catch(IOException|InterruptedException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private void nextGameLoop() {
        //Handle keys.
        try {
            currentScreen.handleInput();
            currentScreen.setKeyEvent(null); //Clear previous input to avoid duplicates.
        } catch(IOException e) {
            throw new RuntimeException(e);
        }
    }

    private void display() throws IOException { //Handle current screen.
        if(window.doResizeIfNecessary() != null) {
            window.clear(); //Clear screen if it resized.
        }

        long now = System.nanoTime();

        if(now-lastDisplayTime > frameTime) {
            lastDisplayTime = now;
            frameCount++;

            TextGraphics textG = window.newTextGraphics();
            currentScreen.display(textG);
            if(currentScreen.isKeybindHelpsShown()) {currentScreen.displayKeybindPopup(textG);}

            window.refresh(Screen.RefreshType.AUTOMATIC);
        }
    }

    public void quit() {
        try {
            Logger logger = LogManager.getRootLogger();
            logger.info("Application exit requested.");
            running = false;
            if(session != null) {
                if(currentScreen instanceof WorldScreen) { //If in the worldscreen, save a screenshot of the map.
                    FileUtil.lastMapScreenshot = ((WorldScreen)currentScreen).getSaveInfoShot();
                } else { //Be sure it isn't carrying over any old screenshots from other worlds, and don't save.
                    FileUtil.lastMapScreenshot = null;
                }
                //Save world.
                logger.info("Saving world...");
                if(FileUtil.saveWorld(session, false)) {
                    logger.info("World backup has been saved to '{}'",
                            FileUtil.saveDir+"/"+session.name+"/session.json");
                } else {logger.info("Saving is disabled!");}
            }
            if(audioThread!=null) {
                audioManager.running = false;
                audioThread.interrupt();
            }
        } catch(RuntimeException|IOException e) {
            try {
                if(audioThread!=null) {audioThread.interrupt();}
                window.close();
            } catch(IOException ex) {
                throw new RuntimeException(e);
            }
            throw new RuntimeException(e);
        }

        try { //Try closing the window.
            window.close();
        } catch(IOException e1) {
            throw new RuntimeException(e1);
        }
    }

    /**
     * Returns the game instance.
     * @return The current instance of the game. There should not exist more than one of these.
     */
    public static Game getInstance() {return instance;}

    public GameSettings getSettings() {
        return settings;
    }

    public AssetManager getAssetManager() {
        return assetManager;
    }

    public AudioManager getAudioManager() {return audioManager;}

    public Screen getWindow() {return window;}

    public Terminal getTerminal() {return terminal;}

    public int getFps() {return fps;}

    public int getTps() {return tps;}
}
