package org.example.mytunes.GUI;

import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import org.example.mytunes.Logik.Song;

public class SearchMetoder {

    private String søgtekst;
    private FilteredList<Song> filtreredeSong;
    private SortedList<Song> sorteredeSong;

    //Opratter de lister som skal bruges, og ligger dem på tabelview med sange.
    protected void filters (MyTunesController mtc) {
        //Opratter filtered og sorted lister til sangene
        filtreredeSong = new FilteredList<>(mtc.songs, s -> true);
        sorteredeSong = new SortedList<>(filtreredeSong);
        sorteredeSong.comparatorProperty().bind(mtc.songsTable.comparatorProperty());
        mtc.songsTable.setItems(sorteredeSong);
    }

    //Når man trygger på søg knappen trækkes det som står i søgefeltet ud og køres gennem filteret.
    protected void search(MyTunesController mtc) {
        søgtekst = mtc.searchTextField.getText().toLowerCase().trim();
        opdaterSongFilter();
    }

    //Når man trykker på "hus" knappen så nulstilles søgningen.
    void resetFilters(MyTunesController mtc) {
        søgtekst = "";
        mtc.searchTextField.clear();
        mtc.songsTable.getSelectionModel().clearSelection();
        opdaterSongFilter();

    }

    /*
    Vi tjekker om der er skrvet noget i søgefeltet,
    Vis der ikke er så sker der ikke noget.
    Vis der er så tjekker vi om det som ståd i søgefeltet passer med en af sangenes title, artist eller den kategori musiken er i.
     */
    protected void opdaterSongFilter() {
        filtreredeSong.setPredicate(s -> {
            if (søgtekst == null) {
                return true;
            }
            boolean titelOk = s.getTitle().toLowerCase().startsWith(søgtekst);
            boolean artistOk = s.getArtist().toLowerCase().startsWith(søgtekst);
            boolean categoryOk = s.getCategory().toLowerCase().startsWith(søgtekst);
            return titelOk || artistOk || categoryOk;
        });
    }
}
