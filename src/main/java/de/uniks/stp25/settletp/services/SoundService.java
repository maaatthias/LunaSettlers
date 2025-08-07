package de.uniks.stp25.settletp.services;


import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.util.*;
import java.awt.*;
import java.net.*;
import javafx.scene.media.*;
import javax.inject.*;

@Singleton
public class SoundService {

    public static final AppLogger log = AppLogger.of(SoundService.class);

    private static final String soundsPath = "/de/uniks/stp25/settletp/assets/sounds/";
    private static boolean muted;

    private MediaPlayer soundPlayer;

    private MediaPlayer ttsPlayer;

    @Inject
    public SoundService() {
    }

    public void playSoundEffect(SoundEnum effect) {
        if (muted || GraphicsEnvironment.isHeadless()) {
            log.debug("SoundService", "Muted.");
            return;
        }

        log.debug("SoundService", "Sound played.");

        // stop playing sounds
        if (soundPlayer != null) {
            soundPlayer.stop();
            soundPlayer.dispose();
        }

        // play new sound
        Media sound = new Media(
            getClass().getResource(soundsPath + effect.getFileName()).toExternalForm());
        soundPlayer = new MediaPlayer(sound);
        soundPlayer.setOnEndOfMedia(soundPlayer::dispose);
        double soundVolume = 0.2;
        soundPlayer.setVolume(soundVolume);
        soundPlayer.play();
    }

    public void playText(String text) {
        if (muted || GraphicsEnvironment.isHeadless() || text.isEmpty()) {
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
        System.out.println(c);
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

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        SoundService.muted = muted;
    }
}
