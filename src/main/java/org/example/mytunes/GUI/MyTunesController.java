package org.example.mytunes.GUI;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaPlayer.Status;
import org.example.mytunes.Lagring.Serialization;
import org.example.mytunes.Logik.Playlist;
import org.example.mytunes.Logik.Song;

import java.io.*;

public class MyTunesController {

    // den tid som Jaudiotagger trækker ud af den valgt fil
    private int valgtTid;
    //Den fil brugeren vælger
    private File valgt;
    private MediaPlayer mp;
    private boolean stopRequested = false;
    private boolean atEndOfMedia = false;
    //listerne som holder henholdsvis alle sange og playlister, samt referace til deres metoder.
    public final ObservableList<Song> songs = FXCollections.observableArrayList();
    private final SongMetoder sm = new SongMetoder();
    public final ObservableList<Playlist> playlists = FXCollections.observableArrayList();
    private final PlaylistMetoder pm = new PlaylistMetoder();
    //Referancen til søge og serialization metoder.
    private final SearchMetoder shm = new SearchMetoder();
    private final Serialization sz = new Serialization();

    @FXML
    protected TableColumn<Song, String> artistSongs;

    @FXML
    protected TableColumn<Song, String> categorySongs;

    @FXML
    protected TableColumn<Playlist, String> namePlaylists;

    @FXML
    protected TableColumn<Song, String> nameSongsOnPlaylists;

    @FXML
    protected TableColumn<Song, String> numberSongsOnPlaylists;

    @FXML
    protected Button playPauseButton;

    @FXML
    protected TableView<Playlist> playlistsTable;

    @FXML
    protected TableView<Song> songsOnPlaylistTable;

    @FXML
    protected TableColumn<Playlist, String> songsPlaylists;

    @FXML
    protected Label currentlyPlayingName;

    @FXML
    protected TableView<Song> songsTable;

    @FXML
    protected TextField searchTextField;

    @FXML
    protected TableColumn<Playlist, String> timePlaylists;

    @FXML
    protected TableColumn<Song, String> timeSongs;

    @FXML
    protected TableColumn<Song, String> titleSongs;

    @FXML
    protected Slider volumeSlider;

    //Volume slider og media player
    @FXML
    public void initialize() throws IOException, ClassNotFoundException {

        sz.læs(this);

        //sætter standard value
        volumeSlider.setValue(25);
        volumeSlider.valueProperty().addListener((obs, oldVal, newValu) ->{
            //tjekker om der er en media player og sætter den til listener value.
            if (mp != null) {
                mp.setVolume(volumeSlider.getValue() / 100.0);
            }
        });

        //Styrer play/pause
        playPauseButton.setOnAction(e -> {
            if (mp == null) {
                return;
            }
            Status status = mp.getStatus();

            if (status == Status.UNKNOWN || status == Status.HALTED) {
                return;
            }

            if (status == Status.PAUSED || status == Status.READY || status == Status.STOPPED) {
                mp.play();
            }
            else {
                mp.pause();
            }
        });

        //Binder playlists til playlistsTable
        playlistsTable.setItems(playlists);

        namePlaylists.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getName()));
        songsPlaylists.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getSongs().size())));
        timePlaylists.setCellValueFactory(data -> new SimpleStringProperty(formatTime(data.getValue().getTotalDuration())));

        //Binder songs til songsTable
        songsTable.setItems(songs);

        titleSongs.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTitle()));
        artistSongs.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getArtist()));
        categorySongs.setCellValueFactory(data ->  new SimpleStringProperty(data.getValue().getCategory()));
        timeSongs.setCellValueFactory(data -> new SimpleStringProperty(formatTime(data.getValue().getDuration())));

        //Binder songs der er på en playliste til songsOnPlaylistTable
        nameSongsOnPlaylists.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getTitle()));
        //numberSongsOnPlaylists.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(songsOnPlaylistTable.getItems().indexOf(data.getValue()) + 1)));
        numberSongsOnPlaylists.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getNumber())));
        numberSongsOnPlaylists.setSortable(false);

        //Sørger for at den playliste man har highlighted viser sine sange i tabellen i midten
        playlistsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, p) -> {
            //For lykken i bunden kører her, så de rigtige numre bliver vist når man skifter playliste
            if (p != null) {
                pm.updateNumbers(p);
                songsOnPlaylistTable.refresh();
            }
            songsOnPlaylistTable.setItems(p == null ? FXCollections.observableArrayList() : FXCollections.observableArrayList(p.getSongs()));
        });

        //Listener på "Songs" table, altså der hvor alle sangene ligger
        //obs = den property som bliver observeret
        //oldSong = den forrige sang man valgte
        //newSong = den nuværende og nyeste sang man har valgt
        songsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSong, newSong) -> {
            if (newSong != null) {
                songsOnPlaylistTable.getSelectionModel().clearSelection();
                loadSong(newSong);
            }
        });

        //Listener på "Songs on Playlist" table, altså de sange i en valgt playlist
        //Virker på samme måde som de listeners ovenover
        songsOnPlaylistTable.getSelectionModel().selectedItemProperty().addListener((obs, oldSong, newSong) -> {
            if (newSong != null) {
                songsTable.getSelectionModel().clearSelection();
                loadSong(newSong);
            }
        });

        shm.filters(this);

    }

    //Ændrer sekunder til timer, minutter og sekunder (tt:mm:ss) eller til minutter og sekunder (m:ss) alt efter hvor meget tid der er.
    //Dividere sekunderne på filen (Fra Jaudiotagger) ud for at finde du af hvad der er i timer, minutter og secunder.
    protected String formatTime(int seconds) {
        int timer = seconds / 3600;
        int minutter = (seconds % 3600) / 60;
        int secunder = seconds % 60;

        if (timer > 0) {
            return String.format("%02d:%02d:%02d", timer, minutter, secunder);
        } else {
            return String.format("%d:%02d", minutter, secunder);
        }
    }

    @FXML
    void playPause(ActionEvent event) {
        //playPause ligger i initialize
    }

    @FXML
    void closeMyTunes(ActionEvent event) {
        Platform.exit();
    }

    @FXML
    void deletePlaylist(ActionEvent event) {
        pm.deletePlaylist(this);
    }

    @FXML
    void editPlaylist(ActionEvent event) {
        pm.editPlaylist(this);
    }

    @FXML
    void newPlaylist(ActionEvent event) {
        pm.newPlaylist(this);
    }

    @FXML
    void songsOnPlayListAdd(ActionEvent event) {
        pm.songsOnPlayListAdd(this);
    }

    @FXML
    void songsOnPlaylistDelete(ActionEvent event) {
        pm.songsOnPlaylistDelete(this);
    }

    @FXML
    void songUp(ActionEvent event) {
        pm.songUp(this);
    }

    @FXML
    void songDown(ActionEvent event) {
        pm.songDown(this);
    }

    private void loadSong(Song song) {
        //"Renser" den gamle mediaplayer
        if (mp != null) {
            mp.stop();
            mp.dispose();
            mp = null;
        }

        //Viser en fejl hvis den fil du prøver at spille ikke længere eksisterer
        File file = new File(song.getMusik());
        if (!file.exists()) {
            visFejl("The sound file could not be found.");
            return;
        }

        //Laver en ny mediaplayer ud fra filens URL, og sætter lydstyrken med det samme
        mp = new MediaPlayer(new Media(file.toURI().toString()));
        mp.setVolume(volumeSlider.getValue() / 100.0);

        //Styrer at knappen ændrer udseende når man klikker på den
        //Udseendet ændres alt afhængigt af om der bliver afspiller noget eller ej
        mp.setOnPlaying(() -> playPauseButton.setText("⏸"));
        mp.setOnPaused(() -> playPauseButton.setText("▶"));
        mp.setOnStopped(() -> playPauseButton.setText("▶"));
        mp.setOnEndOfMedia(() -> {
            if (hasNextSong()) {
                nextSong(null);
            } else {
                mp.stop();
                playPauseButton.setText("▶");
            }
        });

        //Opdaterer navnet på teksten alt efter hvad titlen på den sang du har highlighted er
        currentlyPlayingName.setText(song.getTitle());
        playPauseButton.setText("▶");
    }

    @FXML
    void nextSong(ActionEvent event) {
        //Finder ud af hvilken tabel den nuværende sang kommer fra
        TableView<Song> table;
        if (songsOnPlaylistTable.getSelectionModel().getSelectedIndex() >= 0) {
            table = songsOnPlaylistTable;
        } else if (songsTable.getSelectionModel().getSelectedIndex() >= 0) {
            table = songsTable;
        } else {
            return;
        }

        int index = table.getSelectionModel().getSelectedIndex();

        //Sidste sang i listen = intet sker
        if (index >= table.getItems().size() - 1) {
            return;
        }

        //Flytter markeringen til den næste eller forrige sang som man skipper til
        table.getSelectionModel().select(index + 1);

        if (mp != null && mp.getStatus() != Status.DISPOSED) {
            mp.play();
        }
    }

    @FXML
    void previousSong(ActionEvent event) {
        //Finder ud af hvilken tabel den nuværende sang kommer fra
        TableView<Song> table;
        if (songsOnPlaylistTable.getSelectionModel().getSelectedIndex() >= 0) {
            table = songsOnPlaylistTable;
        } else if (songsTable.getSelectionModel().getSelectedIndex() >= 0) {
            table = songsTable;
        } else {
            return;
        }

        int index = table.getSelectionModel().getSelectedIndex();

        //Første sang i listen = intet sker
        if (index <= 0) {
            return;
        }

        //Flytter markeringen til den næste eller forrige sang som man skipper til
        table.getSelectionModel().select(index - 1);

        if (mp != null && mp.getStatus() != Status.DISPOSED) {
            mp.play();
        }
    }

    //Søgefuntion del 2, del 1 ligger i SearchMetoder. Tager det man har skrevet i søgefeltet og sammenligner det med navne, artister og kategorier på sange.
    @FXML
    void search(ActionEvent event) {
        shm.search(this);
    }

    //Når man trykker på "hus" knappen så nulstilles søgningen
    @FXML
    void resetFilters(ActionEvent event) {
        shm.resetFilters(this);
    }

    @FXML
    void songsDelete(ActionEvent event) {
        sm.songDelete(this);
    }

    @FXML
    void songsEdit(ActionEvent event)  {
        sm.songEdit(this);
    }

    @FXML
    void songsNew(ActionEvent event) {
        sm.songNew(this);
    }

    //Den her metode bruges når brugeren vælger en fil som er ugyldig.
    //Så fanges den og brugeren får vist en besked som man skriver i parametrene.
    public void visFejl(String besked) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("ERROR");
        alert.setHeaderText(null);
        alert.setContentText(besked);
        alert.showAndWait();
    }

    private boolean hasNextSong() {
        TableView<Song> table;
        //Tjekker hvilket table brugeren har klikket på
        if (songsOnPlaylistTable.getSelectionModel().getSelectedIndex() >= 0) {
            table = songsOnPlaylistTable;
        } else if (songsTable.getSelectionModel().getSelectedIndex() >= 0) {
            table = songsTable;
        } else {
            return false;
        }
        //Tjekker om der er en sang efter den nuværende sang
        int index = table.getSelectionModel().getSelectedIndex();
        return index < table.getItems().size() - 1;
    }
}