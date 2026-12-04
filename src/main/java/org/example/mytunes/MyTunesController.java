package org.example.mytunes;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaPlayer.Status;
import javafx.stage.FileChooser;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Optional;
import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.audio.AudioHeader;
import org.jaudiotagger.audio.exceptions.CannotReadException;
import org.jaudiotagger.audio.exceptions.InvalidAudioFrameException;
import org.jaudiotagger.audio.exceptions.ReadOnlyFileException;
import org.jaudiotagger.tag.TagException;

public class MyTunesController {

    //
    private Label welcomeText;
    //den fil brugeren vælger
    private File valgt;
    private MediaPlayer mp;
    //
    private boolean stopRequested = false;
    //
    private boolean atEndOfMedia = false;
    //listerne som holder henholdsvis alle sange og playlister
    protected final ObservableList<Song> songs = FXCollections.observableArrayList();
    private final SongMetoder sm = new SongMetoder();
    private final ObservableList<Playlist> playlists = FXCollections.observableArrayList();
    // den tid som Jaudiotagger trækker ud af den valgt fil
    private int valgtTid;
    //Teksten som skrives i søgefeltet
    private final SearchMetoder shm = new SearchMetoder();


    @FXML
    private TableColumn<Song, String> artistSongs;

    @FXML
    private TableColumn<Song, String> categorySongs;

    @FXML
    private TableColumn<Playlist, String> namePlaylists;

    @FXML
    private TableColumn<Song, String> nameSongsOnPlaylists;

    @FXML
    private TableColumn<Song, String> numberSongsOnPlaylists;

    @FXML
    private Button playPauseButten;

    @FXML
    private TableView<Playlist> playlistsTable;

    @FXML
    private TableView<Song> songsOnPlaylistTable;

    @FXML
    private TableColumn<Playlist, String> songsPlaylists;

    @FXML
    private Label currentlyPlayingName;

    @FXML
    protected TableView<Song> songsTable;

    @FXML
    protected TextField searchTextField;

    @FXML
    private TableColumn<Playlist, String> timePlaylists;

    @FXML
    private TableColumn<Song, String> timeSongs;

    @FXML
    private TableColumn<Song, String> titleSongs;

    @FXML
    private Slider volumeSlider;

    //Tom constructor skal være der!
    public MyTunesController() {
    }

    //Volume slider og media player
    @FXML
    public void initialize() {
        //sætter standard value
        volumeSlider.setValue(25);
        volumeSlider.valueProperty().addListener((obs, oldVal, newValu) ->{
            //tjekker om der er en media player og sætter den til listener value.
            if (mp != null) {
                mp.setVolume(volumeSlider.getValue() / 100.0);
            }
        });

        //Styrer play/pause
        playPauseButten.setOnAction(e -> {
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
                updateNumbers(p);
                songsOnPlaylistTable.refresh(); //???
            }
            songsOnPlaylistTable.setItems(p == null ? FXCollections.observableArrayList() : FXCollections.observableArrayList(p.getSongs()));
        });

        //Listener på "Songs" table, altså der hvor alle sangene ligger
        //obs = den property som bliver observed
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

    //Ændrer sekunder til minutter og sekunder (m:ss)
    protected String formatTime(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    //Lukker programmet
    @FXML
    void closeMyTunes(ActionEvent event) {
        Platform.exit();
    }

    //Gør at man kan slette en playliste
    @FXML
    void deletePlaylist(ActionEvent event) {
        int selectedIndex = playlistsTable.getSelectionModel().getSelectedIndex();

        if (selectedIndex < 0) {
            new Alert(Alert.AlertType.WARNING, "Select a playlist to delete.").showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete this playlist?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);

        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.YES) {
            playlists.remove(selectedIndex);
        }
    }

    //Gør at man kan ændre på en playlistes navn
    @FXML
    void editPlaylist(ActionEvent event) {
        Playlist selected = playlistsTable.getSelectionModel().getSelectedItem();

        if (selected == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a playlist to edit.").showAndWait();
            return;
        }

        Dialog<ButtonType> dialogvindue = new Dialog<>();
        dialogvindue.setTitle("Edit Playlist");
        dialogvindue.setHeaderText("Edit Playlist Name");
        dialogvindue.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextField navnefelt = new TextField(selected.getName());
        navnefelt.setPromptText("Name");

        dialogvindue.getDialogPane().setContent(new VBox(10.0, navnefelt));

        boolean done = false;

        while (!done) {
            Platform.runLater(() -> {
                navnefelt.requestFocus();
                navnefelt.selectAll();
            });

            Optional<ButtonType> knap = dialogvindue.showAndWait();

            if (knap.isPresent() && knap.get() == ButtonType.OK) {
                String name = navnefelt.getText().trim();

                if (name.isEmpty()) {
                    new Alert(Alert.AlertType.WARNING, "The playlist must have a name.").showAndWait();
                } else {
                    selected.setName(name);
                    playlistsTable.refresh();
                    done = true;
                }
            } else {
                done = true;
            }
        }
    }

    @FXML
    void newPlaylist(ActionEvent event) {
        this.valgt = null;
        Dialog<ButtonType> dialogvindue = new Dialog<>();
        dialogvindue.setTitle("Add Playlist");
        dialogvindue.setHeaderText("New Playlist");
        dialogvindue.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        TextField navnefelt = new TextField();
        navnefelt.setPromptText("Name");

        dialogvindue.getDialogPane().setContent(new VBox(10.0, navnefelt));
        Platform.runLater(navnefelt::requestFocus);
        Optional<ButtonType> knap = dialogvindue.showAndWait();

        if (knap.isPresent() && knap.get() == ButtonType.OK) {
            String name = navnefelt.getText().trim();

            if (name.isEmpty()) {
                new Alert(Alert.AlertType.WARNING, "The playlist must have a name.").showAndWait();
                return;
            }

            Playlist p = new Playlist(name, 0, new ArrayList<>());

            playlists.add(p);
        }
    }

    @FXML
    void playPause(ActionEvent event) {
        //playPause ligger i initialize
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

        //Laver en ny mediaplayer hver gang du highlighter en ny sang
        mp = new MediaPlayer(new Media(file.toURI().toString()));
        mp.setVolume(volumeSlider.getValue() / 100.0);

        //Styrer at knappen ændrer udseende når man klikker på den, og om den afspiller noget
        mp.setOnPlaying(() -> playPauseButten.setText("⏸"));
        mp.setOnPaused(() -> playPauseButten.setText("▶"));
        mp.setOnStopped(() -> playPauseButten.setText("▶"));
        mp.setOnEndOfMedia(() -> nextSong(null));

        //Opdaterer navnet på teksten alt efter hvad titlen på den sang du har highlighted er
        currentlyPlayingName.setText(song.getTitle());
        playPauseButten.setText("▶");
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

    //Søgefuntion del 2
    @FXML
    void search(ActionEvent event) {
        shm.search(this);
    }

    //Når man trykker på "hus" knappen så nulstilles søgningen
    @FXML
    void resetFilters(ActionEvent event) {
        shm.resetFilters(this);
    }

    //Røkke funktion
    @FXML
    void songUp(ActionEvent event) {
        Playlist p = playlistsTable.getSelectionModel().getSelectedItem();
        int index = songsOnPlaylistTable.getSelectionModel().getSelectedIndex();

        //Intet er valgt, eller sangen er allerede øverst i listen = intet sker
        if (p == null || index <= 0) {
            return;
        }

        //Den valgte sang bytter plads med sangen over den
        Collections.swap(p.getSongs(), index, index - 1);

        updateNumbers(p);

        //Ombygger playlist tabellen så den nye ordre er aktuel
        songsOnPlaylistTable.setItems(FXCollections.observableArrayList(p.getSongs()));
    }

    @FXML
    void songDown(ActionEvent event) {
        Playlist p = playlistsTable.getSelectionModel().getSelectedItem();
        int index = songsOnPlaylistTable.getSelectionModel().getSelectedIndex();

        //Intet er valgt, eller sangen er allerede nederst i listen = intet sker
        if (p == null || index < 0 || index >= p.getSongs().size() - 1) {
            return;
        }

        //Den valgte sang bytter plads med sangen under den
        Collections.swap(p.getSongs(), index, index + 1);

        updateNumbers(p);

        //Ombygger playlist tabellen så den nye ordre er aktuel
        songsOnPlaylistTable.setItems(FXCollections.observableArrayList(p.getSongs()));
    }

    //Slette, Redigere og opratte song funktioner
    @FXML
    void songsDelete(ActionEvent event) {
        sm.songDelete(this);
    }

    //Gør at man kan ændre en sangs navn, kategori, og hvilken lydfil den bruger
    @FXML
    void songsEdit(ActionEvent event)  {
        sm.songEdit(this);
    }

    @FXML
    void songsNew(ActionEvent event) {
        sm.songNew(this);
    }

    //Slette, Redigere og opratte song funktioner
    @FXML
    void songsOnPlayListAdd(ActionEvent event) {
        Playlist p = playlistsTable.getSelectionModel().getSelectedItem();
        Song s = songsTable.getSelectionModel().getSelectedItem();

        if (p != null && s != null) {
            p.addSong(s);
            updateNumbers(p);
            songsOnPlaylistTable.getItems().add(s);
            playlistsTable.refresh();
        }
    }

    //Sørger for at man kan slette sange fra en playliste, med alerts som sørger for at brugeren er sikker
    @FXML
    void songsOnPlaylistDelete(ActionEvent event) {
        Playlist p = playlistsTable.getSelectionModel().getSelectedItem();
        Song s = songsOnPlaylistTable.getSelectionModel().getSelectedItem();

        if (p == null || s == null) {
            new Alert(Alert.AlertType.WARNING, "Select a song to remove from the playlist.").showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to remove this song from the playlist?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);

        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.YES) {
            p.removeSong(s);
            updateNumbers(p);
            songsOnPlaylistTable.getItems().remove(s);
            playlistsTable.refresh();
        }
    }

    /*
    Den her metode bruges når brugeren vælger en fil som er ugyldig.
    Så fanges den og brugeren får vist en besked som man skriver i parametrene.
    */
    public void visFejl(String besked) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("ERROR");
        alert.setHeaderText(null);
        alert.setContentText(besked);
        alert.showAndWait();
    }

    //Lykken starter fra den første position i listen
    //Den gennemgår listen indtil den har været igennem alle sangene
    //Den bevæger sig til den næste position efter hver runde i lykken
    public void updateNumbers(Playlist p) {
        for (int i = 0; i < p.getSongs().size(); i++) {
            p.getSongs().get(i).setNumber(i + 1);
        }
    }
}