package org.example.mytunes.Logik;

import java.io.Serializable;

public class Song implements Serializable {

    private static final long serialVersionUID = 1L;
    private String title;
    private String artist;
    private String category;
    private int duration;
    private String musik;
    private int number;
    private Playlist playlist;
    private Song song;

    public Song(String title, String artist, String category, int duration, String musik) {
        this.title = title;
        this.artist = artist;
        this.category = category;
        this.duration = duration;
        this.musik = musik;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getArtist() {
        return artist;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getCategory() {
        return category;
    }

    public void setDuration(int duration) {
        this.duration = duration;
    }

    public int getDuration() {
        return duration;
    }

    public void setMusik(String musik) {
        this.musik = musik;
    }

    public String getMusik() {
        return musik;
    }

    public void setNumber(int number) {
        this.number = number;
    }

    public int getNumber() {
        return number;
    }

    public Playlist getPlaylistObjekt() {
        return playlist;
    }

    public Song getSongObjekt() {
        return song;
    }
}