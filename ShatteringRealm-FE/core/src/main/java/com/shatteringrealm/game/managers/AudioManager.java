package com.shatteringrealm.game.managers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.TimeUtils;
import java.util.HashMap;
import java.util.Map;


public class AudioManager implements Disposable {

    private static final String TAG = "AudioManager";
    private static final String PREF_NAME = "shattering_realm_audio_prefs";
    private static final String KEY_MASTER_VOL = "master_volume";
    private static final String KEY_MUSIC_VOL  = "music_volume";
    private static final String KEY_SFX_VOL    = "sfx_volume";
    private static final String KEY_MUSIC_MUTE = "music_muted";
    private static final String KEY_SFX_MUTE   = "sfx_muted";

    private static AudioManager instance;

    private AssetsManager assetsManager;

    // ── Volume Settings (0.0f - 1.0f) ──────────────────────────────────────────
    private float masterVolume = 1.0f;
    private float musicVolume  = 0.8f;
    private float sfxVolume    = 1.0f;
    private boolean musicMuted = false;
    private boolean sfxMuted   = false;

    // ── Current Music State ────────────────────────────────────────────────────
    private Music currentMusic;
    private String currentMusicPath;

    // ── Music Fading / Transition State ────────────────────────────────────────
    private enum FadeState { NONE, FADING_OUT, FADING_IN }
    private FadeState fadeState = FadeState.NONE;
    private float fadeTimer = 0f;
    private float fadeDuration = 0f;
    private String pendingMusicPath = null;
    private boolean pendingMusicLoop = true;
    private final Map<String, Long> lastThrottledPlayMs = new HashMap<>();

    /**
     * Constructs a new AudioManager with an associated AssetsManager.
     */
    public AudioManager(AssetsManager assetsManager) {
        this.assetsManager = assetsManager;
        loadPreferences();
        if (instance == null) {
            instance = this;
        }
    }


    public AudioManager() {
        this(AssetsManager.getInstance());
    }


    public static synchronized AudioManager getInstance() {
        if (instance == null) {
            instance = new AudioManager();
        }
        return instance;
    }

    public void setAssetsManager(AssetsManager assetsManager) {
        this.assetsManager = assetsManager;
    }

    // ── Music Controls ─────────────────────────────────────────────────────────


    public void playMusic(String filePath, boolean loop) {
        if (filePath == null || Gdx.audio == null) return;

        // If the same music is already playing, just verify volume & playback
        if (filePath.equals(currentMusicPath) && currentMusic != null) {
            if (!currentMusic.isPlaying()) {
                currentMusic.setVolume(getEffectiveMusicVolume());
                currentMusic.play();
            }
            return;
        }

        stopMusic();

        Music music = resolveMusic(filePath);
        if (music != null) {
            currentMusic = music;
            currentMusicPath = filePath;
            currentMusic.setLooping(loop);
            currentMusic.setVolume(getEffectiveMusicVolume());
            currentMusic.play();
        }
    }

    public void playMusic(Music music, boolean loop) {
        if (music == null) return;
        stopMusic();
        currentMusic = music;
        currentMusicPath = null;
        currentMusic.setLooping(loop);
        currentMusic.setVolume(getEffectiveMusicVolume());
        currentMusic.play();
    }

    public void fadeMusicTo(String newMusicPath, float duration, boolean loop) {
        if (newMusicPath == null) return;
        if (newMusicPath.equals(currentMusicPath) && currentMusic != null && currentMusic.isPlaying()
            && fadeState != FadeState.FADING_OUT) {
            return;
        }
        if (currentMusic == null || !currentMusic.isPlaying()) {
            playMusic(newMusicPath, loop);
            return;
        }
        this.pendingMusicPath = newMusicPath;
        this.pendingMusicLoop = loop;
        this.fadeDuration = Math.max(duration / 2f, 0.1f);
        this.fadeTimer = this.fadeDuration;
        this.fadeState = FadeState.FADING_OUT;
    }


    public void update(float delta) {
        if (fadeState == FadeState.NONE) return;

        fadeTimer -= delta;
        float progress = MathUtils.clamp(fadeTimer / fadeDuration, 0f, 1f);

        if (fadeState == FadeState.FADING_OUT) {
            if (currentMusic != null) {
                currentMusic.setVolume(getEffectiveMusicVolume() * progress);
            }
            if (fadeTimer <= 0f) {
                stopMusic();
                if (pendingMusicPath != null) {
                    playMusic(pendingMusicPath, pendingMusicLoop);
                    if (currentMusic != null) {
                        currentMusic.setVolume(0f);
                    }
                    fadeState = FadeState.FADING_IN;
                    fadeTimer = fadeDuration;
                } else {
                    fadeState = FadeState.NONE;
                }
            }
        } else if (fadeState == FadeState.FADING_IN) {
            float inVolume = getEffectiveMusicVolume() * (1f - progress);
            if (currentMusic != null) {
                currentMusic.setVolume(inVolume);
            }
            if (fadeTimer <= 0f) {
                if (currentMusic != null) {
                    currentMusic.setVolume(getEffectiveMusicVolume());
                }
                fadeState = FadeState.NONE;
                pendingMusicPath = null;
            }
        }
    }


    public void pauseMusic() {
        if (currentMusic != null && currentMusic.isPlaying()) {
            currentMusic.pause();
        }
    }


    public void resumeMusic() {
        if (currentMusic != null && !currentMusic.isPlaying()) {
            currentMusic.setVolume(getEffectiveMusicVolume());
            currentMusic.play();
        }
    }

    public void stopMusic() {
        if (currentMusic != null) {
            currentMusic.stop();
            currentMusic = null;
            currentMusicPath = null;
        }
        fadeState = FadeState.NONE;
    }

    public boolean isMusicPlaying() {
        return currentMusic != null && currentMusic.isPlaying();
    }

    // ── Sound (SFX) Controls ───────────────────────────────────────────────────


    public long playSound(String filePath) {
        return playSound(filePath, 1.0f, 1.0f, 0.0f);
    }

    public long playSound(String filePath, float volumeMultiplier) {
        return playSound(filePath, volumeMultiplier, 1.0f, 0.0f);
    }

    public long playSound(String filePath, float volumeMultiplier, float pitch, float pan) {
        if (filePath == null || Gdx.audio == null) return -1;
        float finalVolume = getEffectiveSfxVolume(volumeMultiplier);
        if (finalVolume <= 0f) return -1;

        Sound sound = resolveSound(filePath);
        if (sound != null) {
            return sound.play(finalVolume, pitch, pan);
        }
        return -1;
    }

    /**
     * Plays a sound effect only if {@code minIntervalSec} has elapsed since the previous
     * throttled playback of {@code filePath}, preventing overlapping bullet-hell audio clipping.
     */
    public long playSoundThrottled(String filePath, float volumeMultiplier, float minIntervalSec,
                                   float pitchMin, float pitchMax) {
        if (filePath == null || Gdx.audio == null) return -1;
        long now = TimeUtils.millis();
        Long prev = lastThrottledPlayMs.get(filePath);
        long minMs = (long) (Math.max(0f, minIntervalSec) * 1000f);
        if (prev != null && (now - prev) < minMs) {
            return -1;
        }
        lastThrottledPlayMs.put(filePath, now);
        float pitch = (pitchMax > pitchMin) ? MathUtils.random(pitchMin, pitchMax) : pitchMin;
        return playSound(filePath, volumeMultiplier, pitch, 0f);
    }


    public long playSound(Sound sound, float volumeMultiplier, float pitch, float pan) {
        if (sound == null) return -1;
        float finalVolume = getEffectiveSfxVolume(volumeMultiplier);
        if (finalVolume <= 0f) return -1;
        return sound.play(finalVolume, pitch, pan);
    }


    public long loopSound(String filePath, float volumeMultiplier) {
        if (filePath == null || Gdx.audio == null) return -1;
        float finalVolume = getEffectiveSfxVolume(volumeMultiplier);
        if (finalVolume <= 0f) return -1;

        Sound sound = resolveSound(filePath);
        if (sound != null) {
            return sound.loop(finalVolume);
        }
        return -1;
    }


    public void stopSound(String filePath, long soundId) {
        Sound sound = resolveSound(filePath);
        if (sound != null && soundId != -1) {
            sound.stop(soundId);
        }
    }

    // ── Volume & Mute Settings ─────────────────────────────────────────────────

    public float getMasterVolume() {
        return masterVolume;
    }

    public void setMasterVolume(float masterVolume) {
        this.masterVolume = MathUtils.clamp(masterVolume, 0f, 1f);
        updateActiveMusicVolume();
        savePreferences();
    }

    public float getMusicVolume() {
        return musicVolume;
    }

    public void setMusicVolume(float musicVolume) {
        this.musicVolume = MathUtils.clamp(musicVolume, 0f, 1f);
        updateActiveMusicVolume();
        savePreferences();
    }

    public float getSfxVolume() {
        return sfxVolume;
    }

    public void setSfxVolume(float sfxVolume) {
        this.sfxVolume = MathUtils.clamp(sfxVolume, 0f, 1f);
        savePreferences();
    }

    public boolean isMusicMuted() {
        return musicMuted;
    }

    public void setMusicMuted(boolean musicMuted) {
        this.musicMuted = musicMuted;
        updateActiveMusicVolume();
        savePreferences();
    }

    public void toggleMusicMute() {
        setMusicMuted(!musicMuted);
    }

    public boolean isSfxMuted() {
        return sfxMuted;
    }

    public void setSfxMuted(boolean sfxMuted) {
        this.sfxMuted = sfxMuted;
        savePreferences();
    }

    public void toggleSfxMute() {
        setSfxMuted(!sfxMuted);
    }

    public float getEffectiveMusicVolume() {
        if (musicMuted) return 0f;
        return masterVolume * musicVolume;
    }

    public float getEffectiveSfxVolume(float volumeMultiplier) {
        if (sfxMuted) return 0f;
        return MathUtils.clamp(masterVolume * sfxVolume * volumeMultiplier, 0f, 1f);
    }

    private void updateActiveMusicVolume() {
        if (currentMusic != null && fadeState == FadeState.NONE) {
            currentMusic.setVolume(getEffectiveMusicVolume());
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private Music resolveMusic(String filePath) {
        if (assetsManager != null && assetsManager.isLoaded(filePath, Music.class)) {
            return assetsManager.getMusic(filePath);
        }
        if (Gdx.audio == null) {
            return null;
        }
        // Fallback: direct Gdx.audio load if not queued in AssetsManager
        try {
            return Gdx.audio.newMusic(Gdx.files.internal(filePath));
        } catch (Exception e) {
            Gdx.app.error(TAG, "Failed to load music: " + filePath, e);
            return null;
        }
    }

    private Sound resolveSound(String filePath) {
        if (assetsManager != null && assetsManager.isLoaded(filePath, Sound.class)) {
            return assetsManager.getSound(filePath);
        }
        if (Gdx.audio == null) {
            return null;
        }
        // Fallback: direct Gdx.audio load if not queued in AssetsManager
        try {
            return Gdx.audio.newSound(Gdx.files.internal(filePath));
        } catch (Exception e) {
            Gdx.app.error(TAG, "Failed to load sound: " + filePath, e);
            return null;
        }
    }

    // ── Preferences Persistence ────────────────────────────────────────────────

    public void savePreferences() {
        if (Gdx.app == null) return;
        try {
            Preferences prefs = Gdx.app.getPreferences(PREF_NAME);
            prefs.putFloat(KEY_MASTER_VOL, masterVolume);
            prefs.putFloat(KEY_MUSIC_VOL, musicVolume);
            prefs.putFloat(KEY_SFX_VOL, sfxVolume);
            prefs.putBoolean(KEY_MUSIC_MUTE, musicMuted);
            prefs.putBoolean(KEY_SFX_MUTE, sfxMuted);
            prefs.flush();
        } catch (Exception e) {
            Gdx.app.error(TAG, "Could not save audio preferences", e);
        }
    }

    public void loadPreferences() {
        if (Gdx.app == null) return;
        try {
            Preferences prefs = Gdx.app.getPreferences(PREF_NAME);
            this.masterVolume = prefs.getFloat(KEY_MASTER_VOL, 1.0f);
            this.musicVolume  = prefs.getFloat(KEY_MUSIC_VOL, 0.8f);
            this.sfxVolume    = prefs.getFloat(KEY_SFX_VOL, 1.0f);
            this.musicMuted   = prefs.getBoolean(KEY_MUSIC_MUTE, false);
            this.sfxMuted     = prefs.getBoolean(KEY_SFX_MUTE, false);
        } catch (Exception e) {
            Gdx.app.error(TAG, "Could not load audio preferences, using defaults", e);
        }
    }

    // ── Lifecycle ──────────────────────────────────────────────────────────────

    @Override
    public void dispose() {
        stopMusic();
        savePreferences();
        if (instance == this) {
            instance = null;
        }
    }
}
