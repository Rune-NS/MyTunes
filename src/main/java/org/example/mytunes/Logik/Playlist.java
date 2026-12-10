package org.example.mytunes.Logik;

import java.io.Serializable;
import java.util.ArrayList;

public class Playlist implements Serializable {

    private static final long serialVersionUID = 2L;
    private String name;
    private int totalDuration;
    private ArrayList<Song> playlistSongs = new ArrayList<>();
    private Playlist playlist;

    public Playlist(String name, int totalduration, ArrayList<Song> songs) {
        this.name = name;
        this.totalDuration = totalduration;
        this.playlistSongs = songs;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public ArrayList<Song> getSongs() {
        return playlistSongs;
    }

    public int getTotalDuration() {
        int sum = 0;
        for (Song s : playlistSongs) {
            sum += s.getDuration();
        }
        return sum;
    }

    public void addSong(Song s) {
        playlistSongs.add(s);
        totalDuration += s.getDuration();
    }

    public void setSongs(ArrayList<Song> songs) {
        this.playlistSongs = songs;
    }

    public ArrayList<Song> getPlaylistsongs() {
        return playlistSongs;
    }

    public void removeSong(Song s) {
        playlistSongs.remove(s);
    }

    public Playlist getPlaylistObjekt() {
        return playlist;
    }
}