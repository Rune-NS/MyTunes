package org.example.mytunes.GUI;

import javafx.application.Platform;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.example.mytunes.Logik.Song;
import org.example.mytunes.Logik.UgyldigFilException;
import org.jaudiotagger.audio.AudioFile;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.audio.AudioHeader;
import org.jaudiotagger.audio.exceptions.CannotReadException;
import org.jaudiotagger.audio.exceptions.InvalidAudioFrameException;
import org.jaudiotagger.audio.exceptions.ReadOnlyFileException;
import org.jaudiotagger.tag.TagException;
import java.io.File;
import java.io.IOException;
import java.util.Optional;

public class SongMetoder {

    private File valgt;
    private int valgtTid;

    protected void songNew(MyTunesController mtc) {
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
                    //trækker lydfilen ud og finde dens længde (Jaudiotagger)
                    AudioFile lydfil = AudioFileIO.read(fil);
                    AudioHeader header = lydfil.getAudioHeader();
                    //omregner den fra sekunder til formateret tid 0:00
                    int sekunder = header.getTrackLength();
                    valgtTid = sekunder;
                    this.valgt = fil;
                    timefelt.setText(mtc.formatTime(valgtTid));
                    //Skal bruge alle 5 Exception (Krav fra Jaudiotagger)
                } catch (CannotReadException | IOException | TagException | ReadOnlyFileException |
                         InvalidAudioFrameException e) {
                    mtc.visFejl("File could not be read.");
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
                mtc.songs.add(0, ny);
            } catch (UgyldigFilException e) {
                mtc.visFejl(e.getMessage());
            }
        }
    }

    protected void songEdit(MyTunesController mtc) {
        //Finder ud af hvilken sang man skal ændre i
        Song s1 = mtc.songsTable.getSelectionModel().getSelectedItem();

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
        TextField timefelt = new TextField(mtc.formatTime(s1.getDuration()));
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
                    timefelt.setText(mtc.formatTime(valgtTid));
                } catch (CannotReadException | IOException | TagException | ReadOnlyFileException | InvalidAudioFrameException e) {
                    //Fremgangsmåden vis der skulle gå noget galt i programmet, såsom en forkert filtype
                    //jaudiotagger KRÆVER at alle disse exceptions er inkluderet
                    mtc.visFejl("File could not be read.");
                    this.valgt = null;
                    valgtTid = s1.getDuration();
                    timefelt.setText(mtc.formatTime(valgtTid));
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
                mtc.visFejl("A song needs a title and a category.");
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
            mtc.songs.remove(s1);
            mtc.songs.add(0, s1);
            mtc.songsTable.getSelectionModel().select(s1);
        }

        mtc.songsTable.refresh();
        mtc.songsOnPlaylistTable.refresh();

    }

    protected void songDelete(MyTunesController mtc) {
        int selectedIndex = mtc.songsTable.getSelectionModel().getSelectedIndex();

        if (selectedIndex < 0) {
            new Alert(Alert.AlertType.WARNING, "Select a song to delete.").showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete this song?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);

        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.YES) {
            mtc.songs.remove(selectedIndex);
        }

        mtc.songsTable.refresh();
        mtc.songsOnPlaylistTable.refresh();

    }
}