package org.example.ui;

import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaException;
import javafx.scene.media.MediaPlayer;

/** Plays local audio on the JavaFX application thread. */
public final class GameAudio implements AutoCloseable {
    public enum Track {
        HOME("home.wav"), ROUND("round.wav");

        private final String file;

        Track(String file) { this.file = file; }
    }

    private final AudioClip completed = loadEffect("completed.wav", 0.53);
    private final AudioClip walkout = loadEffect("walkout.wav", 0.50);
    private MediaPlayer music;
    private Track track;
    private boolean enabled = true;

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        if (music != null) {
            music.setMute(!enabled);
            if (enabled) music.play();
            else music.pause();
        }
        if (!enabled) {
            if (completed != null) completed.stop();
            if (walkout != null) walkout.stop();
        }
    }

    public void playMusic(Track next) {
        if (track == next) return;
        if (music != null) music.dispose();
        music = null;
        track = next;
        try {
            music = new MediaPlayer(new Media(source(next.file)));
            MediaPlayer player = music;
            player.setOnError(() -> report(next.file, player.getError()));
            player.setCycleCount(MediaPlayer.INDEFINITE);
            player.setVolume(0.22);
            player.setMute(!enabled);
            if (enabled) player.play();
        } catch (MediaException error) {
            report(next.file, error);
        }
    }

    public void activityCompleted() { playEffect(completed); }
    public void visitorWalkedOut() { playEffect(walkout); }

    private void playEffect(AudioClip effect) {
        if (enabled && effect != null) effect.play();
    }

    private static AudioClip loadEffect(String file, double volume) {
        try {
            AudioClip clip = new AudioClip(source(file));
            clip.setVolume(volume);
            return clip;
        } catch (MediaException error) {
            report(file, error);
            return null;
        }
    }

    private static String source(String file) {
        return GameAudio.class.getResource("/org/example/ui/audio/" + file).toExternalForm();
    }

    private static void report(String file, MediaException error) {
        System.err.println("Audio unavailable (" + file + "): " + error.getMessage());
    }

    @Override
    public void close() {
        setEnabled(false);
        if (music != null) music.dispose();
    }
}
