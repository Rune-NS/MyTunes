package org.example.mytunes.GUI;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.example.mytunes.Logik.Playlist;
import org.example.mytunes.Logik.Song;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Optional;

public class PlaylistMetoder {

    //Gør at man kan slette en playliste
    protected void deletePlaylist(MyTunesController mtc) {
        int selectedIndex = mtc.playlistsTable.getSelectionModel().getSelectedIndex();

        if (selectedIndex < 0) {
            new Alert(Alert.AlertType.WARNING, "Select a playlist to delete.").showAndWait();
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, "Are you sure you want to delete this playlist?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);

        Optional<ButtonType> result = confirm.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.YES) {
            mtc.playlists.remove(selectedIndex);
        }
    }

    //Gør at man kan ændre på en playlistes navn
    protected void editPlaylist(MyTunesController mtc) {
        Playlist selected = mtc.playlistsTable.getSelectionModel().getSelectedItem();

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
                    mtc.playlistsTable.refresh();
                    done = true;
                }
            } else {
                done = true;
            }
        }
    }

    protected void newPlaylist(MyTunesController mtc) {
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

            mtc.playlists.add(p);
        }
    }

    //Tilføjer den valgte sang til den valgte playliste
    protected void songsOnPlayListAdd(MyTunesController mtc) {
        Playlist p = mtc.playlistsTable.getSelectionModel().getSelectedItem();
        Song s = mtc.songsTable.getSelectionModel().getSelectedItem();

        if (p != null && s != null) {
            p.addSong(s);
            updateNumbers(p);
            mtc.songsOnPlaylistTable.getItems().add(s);
            mtc.playlistsTable.refresh();
        }
    }

    //Sørger for at man kan slette sange fra en playliste, med alerts som sørger for at brugeren er sikker
    protected void songsOnPlaylistDelete(MyTunesController mtc) {
        Playlist p = mtc.playlistsTable.getSelectionModel().getSelectedItem();
        Song s = mtc.songsOnPlaylistTable.getSelectionModel().getSelectedItem();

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
            mtc.songsOnPlaylistTable.getItems().remove(s);
            mtc.playlistsTable.refresh();
        }
    }

    //Sørger for at man kan rykke sange op i playlisten
    protected void songUp(MyTunesController mtc) {
        Playlist p = mtc.playlistsTable.getSelectionModel().getSelectedItem();
        int index = mtc.songsOnPlaylistTable.getSelectionModel().getSelectedIndex();

        //Intet er valgt, eller sangen er allerede øverst i listen = intet sker
        if (p == null || index <= 0) {
            return;
        }

        //Den valgte sang bytter plads med sangen over den
        Collections.swap(p.getSongs(), index, index - 1);

        updateNumbers(p);

        //Ombygger playlist tabellen så den nye ordre er aktuel
        mtc.songsOnPlaylistTable.setItems(FXCollections.observableArrayList(p.getSongs()));
    }

    //Sørger for at man kan rykke sange op i playlisten
    protected void songDown(MyTunesController mtc) {
        Playlist p = mtc.playlistsTable.getSelectionModel().getSelectedItem();
        int index = mtc.songsOnPlaylistTable.getSelectionModel().getSelectedIndex();

        //Intet er valgt, eller sangen er allerede nederst i listen = intet sker
        if (p == null || index < 0 || index >= p.getSongs().size() - 1) {
            return;
        }

        //Den valgte sang bytter plads med sangen under den
        Collections.swap(p.getSongs(), index, index + 1);

        updateNumbers(p);

        //Ombygger playlist tabellen så den nye ordre er aktuel
        mtc.songsOnPlaylistTable.setItems(FXCollections.observableArrayList(p.getSongs()));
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