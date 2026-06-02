package application;

import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

public final class AudioManager {
    private static MediaPlayer menuMusicPlayer;
    private static MediaPlayer gameMusicPlayer;
    private static MediaPlayer hoverPlayer;
    private static MediaPlayer clickPlayer;

    private AudioManager() {
    }

    public static void playMenuMusic() {
        stopGameMusic();
        menuMusicPlayer = playLoop(menuMusicPlayer, "/audio/Background music.mp3", 0.3);
    }

    public static void playGameMusic() {
        stopMenuMusic();
        gameMusicPlayer = playLoop(gameMusicPlayer, "/audio/In Game Music.mp3", 0.3);
    }

    public static void playHoverSound() {
        hoverPlayer = playOnce(hoverPlayer, "/audio/hover sound.mp3", 0.5);
    }

    public static void playClickSound() {
        clickPlayer = playOnce(clickPlayer, "/audio/click sound.mp3", 0.5);
    }

    public static void stopMenuMusic() {
        if (menuMusicPlayer != null) {
            menuMusicPlayer.stop();
        }
    }

    public static void stopGameMusic() {
        if (gameMusicPlayer != null) {
            gameMusicPlayer.stop();
        }
    }

    public static void stopAllMusic() {
        stopMenuMusic();
        stopGameMusic();
    }

    private static MediaPlayer playLoop(MediaPlayer player, String resource, double volume) {
        MediaPlayer activePlayer = getOrCreatePlayer(player, resource, volume);
        if (activePlayer == null) {
            return player;
        }
        activePlayer.setCycleCount(MediaPlayer.INDEFINITE);
        activePlayer.play();
        return activePlayer;
    }

    private static MediaPlayer playOnce(MediaPlayer player, String resource, double volume) {
        MediaPlayer activePlayer = getOrCreatePlayer(player, resource, volume);
        if (activePlayer == null) {
            return player;
        }
        activePlayer.stop();
        activePlayer.play();
        return activePlayer;
    }

    private static MediaPlayer getOrCreatePlayer(MediaPlayer player, String resource, double volume) {
        if (player != null) {
            return player;
        }
        try {
            MediaPlayer createdPlayer = new MediaPlayer(new Media(AudioManager.class.getResource(resource).toExternalForm()));
            createdPlayer.setVolume(volume);
            return createdPlayer;
        } catch (Exception ex) {
            System.err.println("Error loading audio file " + resource + ": " + ex.getMessage());
            return null;
        }
    }
}
