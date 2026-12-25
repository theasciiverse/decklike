package decklike.assets;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.awt.*;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

public final class AssetManager {
    private final Logger LOGGER = LogManager.getLogger();

    public InputStream getAsset(String link) {
        InputStream ioStream = this.getClass()
                .getResourceAsStream(link);

        if(ioStream == null) {
            ioStream = this.getClass().getClassLoader().getResourceAsStream("decklike/assets/"+link);
            if(ioStream == null) {
                LOGGER.warn("File at path: ({}) could not be not found", link);
            }
        }
        return ioStream;
    }

    public Font getAssetAsFont(String font) {
        InputStream ioStream = getAsset(font);

        if(ioStream == null) {
            LOGGER.debug("Using default font...");
            ioStream = getAsset("font/unifont-15.1.04.otf");
            try {
                assert ioStream != null;
                return Font.createFont(Font.TRUETYPE_FONT, ioStream);
            } catch(IOException|FontFormatException e) {
                throw new RuntimeException(e);
            }
        } else {
            try {
                return Font.createFont(Font.TRUETYPE_FONT, ioStream);
            } catch(IOException|FontFormatException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public AudioInputStream getAssetAsAudio(String link) {
        InputStream ioStream = new BufferedInputStream(this.getAsset(link));

        try {
            return AudioSystem.getAudioInputStream(ioStream);
        } catch(UnsupportedAudioFileException|IOException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean doesResourceExist(String resourceLink) {
        return this.getClass().getResource(resourceLink) != null;
    }
}
