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
    private final ObservableList<Song> songs = FXCollections.observableArrayList();
    private final ObservableList<Playlist> playlists = FXCollections.observableArrayList();
    // den tid som Jaudiotagger trækker ud af den valgt fil
    private int valgtTid;
    //Teksten som skrives i søgefeltet
    private String søgtekst;
    private FilteredList<Song> filtreredeSong;
    private SortedList<Song> sorteredeSong;
    private FilteredList<Playlist> filtreredePlaylister;
    private SortedList<Playlist> sorteredePlaylister;
    //den valgte playliste
    private Playlist valgtPlayliste = null;
    private Song valgtSong = null;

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
    private TableView<Song> songsTable;

    @FXML
    private TextField searchTextField;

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

        //Søgefuntion del 1
        //Filtrere og sortere sangende efter hvad der er skrvet i søge feltet
        filtreredeSong = new FilteredList<>(songs, s -> true);
        songsTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, gammelValgt, nyValgt) -> {
                    valgtSong = nyValgt;
                    opdaterSongFilterTitel();
                    opdaterSongFilterArtist();
                    opdaterSongFilterCategory();
                }
        );

        //filtrere og sortere Songs efter hvad der er skrvet i søge feltet
        filtreredeSong = new FilteredList<>(songs, s -> true);
        sorteredeSong = new SortedList<>(filtreredeSong);
        sorteredeSong.comparatorProperty().bind(songsTable.comparatorProperty());
        songsTable.setItems(sorteredeSong);
    }

    //Ændrer sekunder til minutter og sekunder (m:ss)
    private String formatTime(int seconds) {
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
        søgtekst = searchTextField.getText().toLowerCase().trim();
        opdaterSongFilterTitel();
        opdaterSongFilterArtist();
        opdaterSongFilterCategory();
        søg(søgtekst);
    }

    //Når man trykker på "hus" knappen så nulstilles søgningen
    @FXML
    void resetFilters(ActionEvent event) {
        søgtekst = "";
        searchTextField.clear();
        songsTable.getSelectionModel().clearSelection();
        playlistsTable.getSelectionModel().clearSelection();
        opdaterSongFilterTitel();
        opdaterSongFilterArtist();
        opdaterSongFilterCategory();
    }

    private void opdaterSongFilterTitel() {
        filtreredeSong.setPredicate(s -> {
            boolean songOk = (valgtSong == null) || s.getSongObjekt() == valgtSong;
            boolean titelOk = s.getTitle().toLowerCase().contains(søgtekst);
            return songOk && titelOk;
        });
    }

    private void opdaterSongFilterArtist() {
        filtreredeSong.setPredicate(s -> {
            boolean songOk = (valgtSong == null) || s.getSongObjekt() == valgtSong;
            boolean artistOk = s.getArtist().toLowerCase().contains(søgtekst);
            return songOk && artistOk;
        });
    }

    private void opdaterSongFilterCategory() {
        filtreredeSong.setPredicate(s -> {
            boolean songOk = (valgtSong == null) || s.getSongObjekt() == valgtSong;
            boolean categoryOk = s.getCategory().toLowerCase().contains(søgtekst);
            return songOk && categoryOk;
        });
    }

    private boolean søg(String søgtekst) {
        for (Song s : songs) {
            if (s.getTitle().toLowerCase().contains(søgtekst)) {
                return true;
            } else if (s.getArtist().toLowerCase().contains(søgtekst)) {
                return  true;
            } else if (s.getCategory().toLowerCase().contains(søgtekst)) {
                return true;
            }
        }
        return false;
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
        int selectedIndex = songsTable.getSelectionModel().getSelectedIndex();

        if (selectedIndex < 0) {
            new Alert(Alert.AlertType.WARNING, "Select a song to delete.").showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete this song?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);

        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.YES) {
            songs.remove(selectedIndex);
        }
    }

    //Gør at man kan ændre en sangs navn, kategori, og hvilken lydfil den bruger
    @FXML
    void songsEdit(ActionEvent event)  {
        //Finder ud af hvilken sang man skal ændre i
        Song s1 = songsTable.getSelectionModel().getSelectedItem();

        //Hvis man ikke vælger noget, bliver brugeren advaret og stoppet
        if (s1 == null) {
            new Alert(Alert.AlertType.WARNING, "Please select a song to edit.").showAndWait();
            return;
        }

        //Resetter "picked file" stadiet, og bruger filens default duration
        this.valgt = null;
        valgtTid = s1.getDuration();

        //Laver selve dialog vinduet
        Dialog<ButtonType> dialogvindue = new Dialog<>();
        dialogvindue.setTitle("Edit Song");
        dialogvindue.setHeaderText("Edit Song");
        dialogvindue.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        //Laver en liste af musik kategorier som brugeren kan vælge fra
        ComboBox<String> CategoryComboBox = new ComboBox<>();
        CategoryComboBox.getItems().addAll("Blues", "Classical", "Country", "Electronic", "Hip Hop", "Jazz", "Pop", "Rap", "Reggae", "Rock");

        //Sørger for at programmet viser de data der allerede står i det oprettede objekt
        TextField titelfelt = new TextField(s1.getTitle());
        TextField artistfelt = new TextField(s1.getArtist());
        CategoryComboBox.setValue(s1.getCategory());

        //Sørger for at programmet viser den valgte fils længde i m:ss tidsformat
        //Den er ikke editable fordi programmet tager filens længde direkte fra filen
        TextField timefelt = new TextField(formatTime(s1.getDuration()));
        timefelt.setEditable(false);

        //Laver selve file chooser, som starter i maskinens rod ("/")
        //Kun .mp3 og .wav filer kan vælges
        FileChooser filechooser = new FileChooser();
        File mappe = new File("/");
        if (mappe.isDirectory()) {
            filechooser.setInitialDirectory(mappe);
        }
        filechooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Sound Files", "*.mp3", "*.wav"));

        //Styrer det der sker når man klikker på "File" knappen
        Button b = new Button("File");
        b.setOnAction(event1 -> {
            //Åbner file chooser oven på dialog vinduet
            File fil = filechooser.showOpenDialog(b.getScene().getWindow());
            if (fil != null) {
                try {
                    //Her får jaudiotagger lov til at læse filen og få dens længde i sekunder
                    AudioFile lydfil = AudioFileIO.read(fil);
                    AudioHeader header = lydfil.getAudioHeader();
                    valgtTid = header.getTrackLength();
                    //Her husker programmet den nye fil og viser dens længe i "Time" feltet
                    this.valgt = fil;
                    timefelt.setText(formatTime(valgtTid));
                } catch (CannotReadException | IOException | TagException | ReadOnlyFileException | InvalidAudioFrameException e) {
                    //Fremgangsmåden vis der skulle gå noget galt i programmet, såsom en forkert filtype
                    //jaudiotagger KRÆVER at alle disse exceptions er inkluderet
                    visFejl("File could not be read.");
                    this.valgt = null;
                    valgtTid = s1.getDuration();
                    timefelt.setText(formatTime(valgtTid));
                }
            }
        });

        //Uden denne linje ville dialog vinduet være tomt
        dialogvindue.getDialogPane().setContent(new VBox(10.0, titelfelt, artistfelt, CategoryComboBox, b, timefelt));

        //Programmet sættes på pause indtil brugeren klikker på "OK" knappen
        Optional<ButtonType> knap = dialogvindue.showAndWait();

        //Gemmer ændringerne, men kun hvis brugeren har klikket på "OK"
        //Hvis brugeren klikker på "Cancel" kasseres alle ændringer
        if (knap.isPresent() && knap.get() == ButtonType.OK) {
            //Her bliver ændringerne valideret og der tjekkes om de passer
            if (titelfelt.getText().trim().isEmpty() || CategoryComboBox.getValue() == null) {
                visFejl("A song needs a title and a category.");
                return;
            }

            //Disse tre værdier bliver altid opdateret
            s1.setTitle(titelfelt.getText());
            s1.setArtist(artistfelt.getText());
            s1.setCategory(CategoryComboBox.getValue());

            //Filnavnet skal kun opdateres hvis en NY fil blev valgt
            if (this.valgt != null) {
                s1.setMusik(this.valgt.getAbsolutePath());
                s1.setDuration(valgtTid);
            }

            //Tabellen bliver opdateret med de nye ændringer
            //Den sang som blev ændret bliver sendt til toppen og highlighted, så brugeren kan se hvilken sang der blev ændret
            songs.remove(s1);
            songs.add(0, s1);
            songsTable.getSelectionModel().select(s1);
        }
    }

    @FXML
    void songsNew(ActionEvent event) {
        //Stiller vinduet op med sine tekst felter og combobox
        //Henter den valgte fils tid og formatere den til mm:ss.
        this.valgt = null;
        valgtTid = 0;
        Dialog<ButtonType> dialogvindue = new Dialog<>();
        dialogvindue.setTitle("Add Song");
        dialogvindue.setHeaderText("New Song");
        dialogvindue.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        ComboBox<String> CategoryComboBox = new ComboBox<>();
        TextField titelfelt = new TextField();
        TextField artistfelt = new TextField();
        CategoryComboBox.getItems().addAll("Blues", "Classical", "Country", "Electronic", "Hip Hop", "Jazz", "Pop", "Rap", "Reggae", "Rock");
        TextField timefelt = new TextField();
        titelfelt.setPromptText("Title");
        artistfelt.setPromptText("Artist");
        CategoryComboBox.setPromptText("Category");
        timefelt.setPromptText("Time");
        //Setter feltet til at det ikke kan redigeres af brugeren, fordi vi via jaudiotagger henter længden af sangen.
        timefelt.setEditable(false);
        //Setter FileChooser op med filter på mp3 og wav filer.
        FileChooser filechooser = new FileChooser();
        Button b = new Button("Fil");
        b.setOnAction((event1) -> {
            File mappe = new File("/");
            if (mappe.isDirectory()) {
                filechooser.setInitialDirectory(new File("/"));
            }
            //Sætter stifinderen til at vise mp3 og wav filer
            FileChooser.ExtensionFilter lydFilter = new FileChooser.ExtensionFilter("Lydfilter", "*.mp3", "*.wav");
            filechooser.getExtensionFilters().add(lydFilter);

            File fil = filechooser.showOpenDialog(b.getScene().getWindow());
            if (fil != null) {
                try {
                    //trækker lydfilen ud og finde dens længde
                    AudioFile lydfil = AudioFileIO.read(fil);
                    AudioHeader header = lydfil.getAudioHeader();
                    //omregner den fra sekunder til formateret tid fx 0:00
                    int sekunder = header.getTrackLength();
                    valgtTid = sekunder;
                    this.valgt = fil;
                    timefelt.setText(formatTime(valgtTid));
                    //Skal bruge alle 5 catch (Krav fra Jaudiotagger)
                } catch (CannotReadException | IOException | TagException | ReadOnlyFileException | InvalidAudioFrameException e) {
                    visFejl("File could not be read.");
                    this.valgt = null;
                    valgtTid = 0;
                    timefelt.clear();
                }
            }
        });

        dialogvindue.getDialogPane().setContent(new VBox(10.0, titelfelt, artistfelt, CategoryComboBox, b, timefelt));
        Platform.runLater(titelfelt::requestFocus);
        Optional<ButtonType> knap = dialogvindue.showAndWait();

        if (knap.isPresent() && knap.get() == ButtonType.OK) {

            if (CategoryComboBox.getValue() == null) {
                System.out.println("Choose a category.");
                return;
            }
            //Tjekker at der er valgt en fil og det er en mp3 eller wav.
            //Viser også om det er OK at oprette en ny sang.
            try {
                //gør obs på at man skal vælge en fil for at oprette en ny sang.
                if (this.valgt == null) {
                    throw new UgyldigFilException("Choose a Sound File.");
                }
                //sørger for at man bliver gjort obs på at man skal vælge mp3 eller wav.
                String navn = this.valgt.getName().toLowerCase();
                if (!navn.endsWith(".mp3")&& !navn.endsWith(".wav")) {
                    throw new UgyldigFilException("File must be .mp3 or .wav.");
                }

                //Laver det som står i timefelt om til en int. (Her få vi filens længde i sekunder)
                int time = valgtTid;
                String musik = this.valgt.getAbsolutePath();
                Song ny = new Song(titelfelt.getText(), artistfelt.getText(), CategoryComboBox.getValue(), time, musik);
                songs.add(0, ny);
            } catch (UgyldigFilException e) {
                visFejl(e.getMessage());
            }
        }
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