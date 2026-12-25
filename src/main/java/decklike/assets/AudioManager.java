package decklike.assets;

import decklike.Game;
import decklike.option.GameSettings;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import org.apache.logging.log4j.LogManager;
import org.checkerframework.checker.nullness.qual.Nullable;

import javax.sound.sampled.*;
import java.io.IOException;
import java.util.List;
import java.util.Map;

public class AudioManager implements Runnable {
    public volatile boolean running = true;

    private final Game game = Game.getInstance();
    private final GameSettings settings = game.getSettings();

    private final int MAXONGOINGMISC = 9;
    private final int MAXONGOINGMENU = 4;
    private int openMiscClips = 0;
    private int openMenuClips = 0;

    private final Object2ObjectMap<String, AudioType> queue = new Object2ObjectOpenHashMap<>();
    private final List<ForceQueueItem> forceQueue = new ObjectArrayList<>();

    private final Object2ObjectMap<String, Clip[]> miscCache = new Object2ObjectOpenHashMap<>();
    private final Object2ObjectMap<String, Clip[]> menuCache = new Object2ObjectOpenHashMap<>();

    private final AssetManager assetManager = game.getAssetManager();

    /**
     *
     * @param audioResource The filename of the audio resource, including the extension.
     * @param type The type of audio. This applies the complete path necessary to find the file or determines the cache to retrieve from.
     * @return If the audio resource specified exists as a file.
     */
    public synchronized boolean queueSound(String audioResource, AudioType type) {
        String audioPath = type.path+audioResource;
        Clip cached = type.cacheGetter.getCache(this, audioResource);
        if(cached != null || assetManager.doesResourceExist(audioPath)) {
            if(settings.masterVolume == 0 || type.volumeGetter.getVolume(settings) == 0) {return true;}

            queue.put(audioResource, type);
            notifyAll();
            return true;
        }
        return false;
    }
    /**
     * Play an audio file while bypassing systems to bar too many sounds, or duplicate sounds, playing at once.
     * @param type          The type of audio. Used to determine directory and volume.
     * @param audioResource The filename of the audio resource, including the extension.
     * @return If the audio resource specified exists as a file.
     */
    public synchronized boolean queueForcedSound(AudioType type, String audioResource) {
        String audioPath = type.path+audioResource;
        Clip cached = type.cacheGetter.getCache(this, audioResource);
        if(cached != null || assetManager.doesResourceExist(audioPath)) {
            if(settings.masterVolume == 0 || type.volumeGetter.getVolume(settings) == 0) {return true;}

            forceQueue.add(new ForceQueueItem(audioResource, type));
            notifyAll();
            return true;
        }
        return false;
    }

    /**
     * Method by which the AudioManager's thread handles items under the forceQueue list.
     * @param type          The type of audio. Used to determine directory and volume.
     * @param audioResource The filename of the audio resource, including the extension.
     */
    private void forcePlay(AudioType type, String audioResource) {
        String audioPath = type.path+audioResource;
        float volume = type.volumeGetter.getVolume(settings)*(settings.masterVolume/10f);
        AudioInputStream audio = assetManager.getAssetAsAudio(audioPath);

        Clip clip = openClip(audio, volume);
        clip.addLineListener(event -> {
            if(event.getType() == LineEvent.Type.STOP) {clip.close();}
        });
    }

    /**
     * Used by AudioType in determining which category to select for request. Not recommended for use outside audio classes.
     * @param audioResource The filename of the audio resource, including the extension.
     */
    public void requestMisc(String audioResource) {
        String audioPath = AudioType.MISC.path+audioResource;
        Clip cached = getFromMiscCache(audioResource);
        if(openMiscClips <= MAXONGOINGMISC) {
            float volume = AudioType.MISC.volumeGetter.getVolume(settings)*(settings.masterVolume/10f);

            AudioInputStream audio;
            //Cache if this sound is uncached.
            if(cached == null) {
                if(settings.cacheSounds) {
                    Clip[] toCache = new Clip[MAXONGOINGMISC/3];
                    for(int i = 0; i < MAXONGOINGMISC/3; i++) {
                        audio = assetManager.getAssetAsAudio(audioPath);
                        Clip clip = silentOpenClip(audio, volume);

                        clip.addLineListener(event -> {
                            if(event.getType() == LineEvent.Type.STOP) {
                                openMiscClips--;
                                clip.stop();
                            }
                        });
                        toCache[i] = clip;
                    }
                    miscCache.put(audioResource, toCache);

                    reopenClip(toCache[0], volume);
                } else {
                    audio = assetManager.getAssetAsAudio(audioPath);
                    Clip clip = openClip(audio, volume);

                    clip.addLineListener(event -> {
                        if(event.getType() == LineEvent.Type.STOP) {
                            openMiscClips--;
                            clip.close();
                        }
                    });
                }
            } else {
                reopenClip(cached, volume);
            }

            openMiscClips++;
        }

    }

    /**
     *  Used by AudioType in determining which category to select for request. Not recommended for use outside audio classes.
     * @param audioResource The filename of the audio resource, including the extension.
     */
    public void requestMenu(String audioResource) {
        String audioPath = AudioType.MENU.path+audioResource;
        Clip cached = getFromMenuCache(audioResource);
        if(openMenuClips <= MAXONGOINGMENU) {
            float volume = AudioType.MENU.volumeGetter.getVolume(settings)*(settings.masterVolume/10f);

            AudioInputStream audio;
            //Cache if this sound is uncached.
            if(cached == null) {
                if(settings.cacheSounds) {
                    Clip[] toCache = new Clip[MAXONGOINGMENU];
                    for(int i = 0; i < MAXONGOINGMENU; i++) {
                        audio = assetManager.getAssetAsAudio(audioPath);
                        Clip clip = silentOpenClip(audio, volume);

                        clip.addLineListener(event -> {
                            if(event.getType() == LineEvent.Type.STOP) {
                                openMenuClips--;
                                clip.stop();
                            }
                        });
                        toCache[i] = clip;
                    }
                    menuCache.put(audioResource, toCache);

                    reopenClip(toCache[0], volume);
                } else {
                    audio = assetManager.getAssetAsAudio(audioPath);
                    Clip clip = openClip(audio, volume);

                    clip.addLineListener(event -> {
                        if(event.getType() == LineEvent.Type.STOP) {
                            openMenuClips--;
                            clip.close();
                        }
                    });
                }
            } else {
                reopenClip(cached, volume);
            }

            openMenuClips++;
        }
    }

    private void reopenClip(Clip clip, float volume) {
        clip.stop();
        clip.setFramePosition(0);
        setVolume(clip, volume);
        clip.start();
    }

    private Clip openClip(AudioInputStream audio, float volume) {
        Clip clip;
        try {
            clip = AudioSystem.getClip();
            clip.open(audio);
            setVolume(clip, volume);
            clip.start();
        } catch(LineUnavailableException|IOException e) {
            throw new RuntimeException(e);
        }
        return clip;
    }

    private Clip silentOpenClip(AudioInputStream audio, float volume) {
        Clip clip;
        try {
            clip = AudioSystem.getClip();
            clip.open(audio);
            setVolume(clip, volume);
        } catch(LineUnavailableException|IOException e) {
            throw new RuntimeException(e);
        }
        return clip;
    }

    @Nullable
    public Clip getFromMiscCache(String audioResource) {
        Clip[] cached = miscCache.getOrDefault(audioResource, null);
        if(cached == null) {return null;}
        for(Clip clip : cached) {
            if(clip == null) {return null;}
            else if(!clip.isActive()) {return clip;}
        }
        return cached[cached.length-1]; //Return the last clip if they're all running, and just start/stop that as needed.
    }

    @Nullable
    public Clip getFromMenuCache(String audioResource) {
        Clip[] cached = menuCache.getOrDefault(audioResource, null);
        if(cached == null) {return null;}
        for(Clip clip : cached) {
            if(clip == null) {return null;}
            else if(!clip.isActive()) {return clip;}
        }
        return cached[cached.length-1]; //Return the last clip if they're all running, and just start/stop that as needed.
    }

    public float getVolume(Clip clip) {
        FloatControl gainControl = (FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);
        return (float)Math.pow(10f, gainControl.getValue()/20f);
    }

    public void setVolume(Clip clip, float volume) {
        if(volume < 0f || volume > 1f) {throw new IllegalArgumentException("Volume not valid: "+volume);}
        FloatControl gainControl = (FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);
        gainControl.setValue(20f*(float)Math.log10(volume));
    }

    public void run() {
        try {
            while(running) {
                Map<String, AudioType> requested;
                List<ForceQueueItem> forced;
                synchronized(this) { //The game's thread fills these.
                    while(running && queue.isEmpty() && forceQueue.isEmpty()) {
                        try {
                            wait(1000);
                        } catch(InterruptedException e) {
                            LogManager.getLogger().warn("AudioManager thread interrupted while active.");
                        }
                    }
                    requested = new Object2ObjectOpenHashMap<>(queue);
                    forced = new ObjectArrayList<>(forceQueue);
                    queue.clear();
                    forceQueue.clear();
                }
                for(Map.Entry<String, AudioType> entry : requested.entrySet()) {
                    entry.getValue().soundRequester.requestSound(this, entry.getKey());
                }
                for(ForceQueueItem entry : forced) {
                    forcePlay(entry.type(), entry.audioResource());
                }
            }
        } catch(Exception e) { //Log stacktrace if audio thread crashes.
            StringBuilder stackTrace = new StringBuilder(e.toString()).append("\n");
            StackTraceElement[] trace = e.getStackTrace();

            for(StackTraceElement traceElement : trace) {
                stackTrace.append("\tat ").append(traceElement).append("\n");
            }

            for(Throwable se : e.getSuppressed()) {
                stackTrace.append(se);
            }
            stackTrace.append("\n");

            Throwable cause = e.getCause();
            if(cause != null) {
                stackTrace.append(cause);
            }

            LogManager.getRootLogger().error(stackTrace.toString());
        }
    }
}
