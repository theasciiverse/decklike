package decklike.assets;

import decklike.option.GameSettings;

import javax.sound.sampled.Clip;

public enum AudioType {
    MENU("audio/misc/",
            (s) -> s.menuVolume/10f, AudioManager::getFromMenuCache, AudioManager::requestMenu),
    MISC("audio/misc/",
            (s) -> s.miscVolume/10f, AudioManager::getFromMiscCache, AudioManager::requestMisc);
    public final String path;
    public final VolumeGetter volumeGetter;
    public final CacheGetter cacheGetter;
    public final SoundRequester soundRequester;

    AudioType(String path, VolumeGetter volumeGetter, CacheGetter cacheGetter, SoundRequester soundRequester) {
        this.path = path;
        this.volumeGetter = volumeGetter;
        this.cacheGetter = cacheGetter;
        this.soundRequester = soundRequester;
    }

    public interface VolumeGetter {
        /** Get this AudioType's specific volume, not accounting for master volume. */
        float getVolume(GameSettings settings);
    }

    public interface CacheGetter {
        /** Get this AudioType's specific volume, not accounting for master volume. */
        Clip getCache(AudioManager audioManager, String resource);
    }

    public interface SoundRequester {
        /** Sends a request to the provided AudioManager instance to play the provided sound.*/
        void requestSound(AudioManager audioManager, String resource);
    }
}
