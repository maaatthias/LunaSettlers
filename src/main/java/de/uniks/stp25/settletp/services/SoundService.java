package de.uniks.stp25.settletp.services;


import de.uniks.stp25.settletp.*;
import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.util.*;
import java.awt.*;
import java.net.*;
import java.util.*;
import javafx.scene.media.*;
import javax.inject.*;

@Singleton
public class SoundService {

    public static final AppLogger log = AppLogger.of(SoundService.class);

    private static final String soundsPath = "/de/uniks/stp25/settletp/assets/sounds/";
    private static final String musicPath = "/de/uniks/stp25/settletp/assets/music/";
    public static final String KEY_MUSIC_VOL = "musicVolume";
    public static final String KEY_MUSIC_MUTED = "musicMuted";
    public static final String KEY_VFX_VOL = "vfxVolume";
    public static final String KEY_VFX_MUTED = "vfxMuted";

    private final PersistenceManager persistenceManager;

    private static boolean mutedVFX;
    private static boolean mutedMusic;

    private MediaPlayer vfxPlayer;
    private MediaPlayer musicPlayer;

    private double vfxVolume;
    private double musicVolume;

    private MediaPlayer ttsPlayer;

    @Inject
    public SoundService(PersistenceManager persistenceManager) {
        this.persistenceManager = persistenceManager;
        // load previous values or set to default
        Double savedMusicVol = persistenceManager.get(KEY_MUSIC_VOL, Double.class);
        musicVolume = savedMusicVol != null ? savedMusicVol : 0.6;
        Boolean savedMusicMuted = persistenceManager.get(KEY_MUSIC_MUTED, Boolean.class);
        this.setMusicMuted(savedMusicMuted != null ? savedMusicMuted : false);
        Double savedVfxVol = persistenceManager.get(KEY_VFX_VOL, Double.class);
        vfxVolume = savedVfxVol != null ? savedVfxVol : 0.6;
        Boolean savedVfxMuted = persistenceManager.get(KEY_VFX_MUTED, Boolean.class);
        this.setVFXMuted(savedVfxMuted != null ? savedVfxMuted : false);
    }

    public void playSoundEffect(SoundEnum effect) {
        if (mutedVFX || GraphicsEnvironment.isHeadless()) {
            log.debug("SS", "Muted VXF.");
            return;
        }

        log.debug("SS", "VFX played.");

        // stop playing sounds
        if (vfxPlayer != null) {
            vfxPlayer.stop();
            vfxPlayer.dispose();
            vfxPlayer = null;
        }

        // play new sound
        Media sound = new Media(
            Objects.requireNonNull(getClass().getResource(soundsPath + effect.getFileName()))
                .toExternalForm());
        vfxPlayer = new MediaPlayer(sound);
        vfxPlayer.setOnEndOfMedia(() -> {
            vfxPlayer.stop();
            vfxPlayer.dispose();
            vfxPlayer = null;
        });
        double soundVolume = this.vfxVolume;
        vfxPlayer.setVolume(soundVolume);
        vfxPlayer.play();
    }

    public void playMusic() {
        if (mutedMusic || GraphicsEnvironment.isHeadless()) {
            return;
        }

        // check if music is currently playing
        if (musicPlayer != null &&
            (musicPlayer.getStatus() == MediaPlayer.Status.PLAYING ||
                musicPlayer.getStatus() == MediaPlayer.Status.PAUSED)) {
            return;
        }

        Media sound = new Media(
            Objects.requireNonNull(getClass().getResource(musicPath + "lobby-music.mp3"))
                .toExternalForm());

        musicPlayer = new MediaPlayer(sound);
        musicPlayer.setCycleCount(MediaPlayer.INDEFINITE);
        musicPlayer.setVolume(this.musicVolume);
        musicPlayer.play();
    }

    public void stopMusic() {
        // stop playing music
        if (musicPlayer != null) {
            musicPlayer.stop();
            musicPlayer.dispose();
            musicPlayer = null;
        }
    }

    public void playText(String text) {
        if (!Constants.DEV_MODE || mutedVFX || GraphicsEnvironment.isHeadless() || text.isEmpty()) {
            if (ttsPlayer != null) {
                ttsPlayer.stop();
                ttsPlayer.dispose();
            }
            return;
        }

        char[] letters = text.toCharArray();
        String sound = String.valueOf(text.toCharArray()[0]);
        if (text.length() >= 3 && letters[0] == 's' && letters[1] == 'c'
            && text.toCharArray()[2] == 'h') {
            // sch
            sound = "sch";
            text = text.substring(3);
        } else if (text.length() >= 2 && letters[0] == 'c' && letters[1] == 'h') {
            // ch
            sound = "ch";
            text = text.substring(2);
        } else if (text.length() >= 2 && letters[0] == 'i' && letters[1] == 'e') {
            // ie to i
            sound = "i";
            text = text.substring(2);
        } else if (letters[0] == 'x') {
            // x as ks
            sound = "k";
            text = "s" + text.substring(1);
        } else if (letters[0] == 'y') {
            // y as j
            sound = "j";
            text = text.substring(1);
        } else if (letters[0] == 'v') {
            // v as f
            sound = "f";
            text = text.substring(1);
        } else {
            text = text.substring(1);
        }
        // remove double letters
        if (!text.isEmpty() && sound.equals(String.valueOf(text.toCharArray()[0]))) {
            text = text.substring(1);
        }

        playLetter(sound, text);
    }

    private void playLetter(String c, String word) {
        URL file = getClass().getResource(
            soundsPath + "letters/Ralf_Letter_" + c.toUpperCase() + ".mp4");
        if (file == null) {
            playText(word);
            return;
        }

        Media sound = new Media(file.toExternalForm());
        ttsPlayer = new MediaPlayer(sound);
        ttsPlayer.setOnEndOfMedia(() -> {
            ttsPlayer.stop();
            ttsPlayer.dispose();
            playText(word);
        });
        double soundVolume = 0.2;
        ttsPlayer.setVolume(soundVolume);
        ttsPlayer.play();
    }

    public boolean isVFXMuted() {
        return mutedVFX;
    }

    public void setVFXMuted(boolean muted) {
        SoundService.mutedVFX = muted;
        persistenceManager.put(KEY_VFX_MUTED, muted);
    }

    public boolean isMusicMuted() {
        return mutedMusic;
    }

    public void setMusicMuted(boolean muted) {
        SoundService.mutedMusic = muted;
        persistenceManager.put(KEY_MUSIC_MUTED, muted);
        if (muted) {
            stopMusic();
        } else {
            playMusic();
        }
    }

    public void setVFXVolume(double volume) {
        if (volume >= 0 && volume <= 1) {
            this.vfxVolume = volume;
            if (vfxPlayer != null) {
                vfxPlayer.setVolume(volume);
            }
            persistenceManager.put(KEY_VFX_VOL, volume);
        }
    }

    public double getVFXVolume() {
        return vfxVolume;
    }

    public void setMusicVolume(double volume) {
        if (volume >= 0 && volume <= 1) {
            this.musicVolume = volume;
            if (musicPlayer != null) {
                musicPlayer.setVolume(this.musicVolume);
            }
            persistenceManager.put(KEY_MUSIC_VOL, volume);
        }
    }

    public double getMusicVolume() {
        return musicVolume;
    }

}