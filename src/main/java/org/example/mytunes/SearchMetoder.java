package org.example.mytunes;

import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;

public class SearchMetoder {

    private String søgtekst;
    private FilteredList<Song> filtreredeSong;
    private SortedList<Song> sorteredeSong;
    private Song valgtSong = null;

    protected void filters (MyTunesController mtc) {
        filtreredeSong = new FilteredList<>(mtc.songs, s -> true);
        mtc.songsTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, gammelValgt, nyValgt) -> {
                    valgtSong = nyValgt;
                    opdaterSongFilterTitel();
                    opdaterSongFilterArtist();
                    opdaterSongFilterCategory();
                }
        );

        //filtrere og sortere Songs efter hvad der er skrvet i søge feltet
        filtreredeSong = new FilteredList<>(mtc.songs, s -> true);
        sorteredeSong = new SortedList<>(filtreredeSong);
        sorteredeSong.comparatorProperty().bind(mtc.songsTable.comparatorProperty());
        mtc.songsTable.setItems(sorteredeSong);
    }

    protected void search(MyTunesController mtc) {
        søgtekst = mtc.searchTextField.getText().toLowerCase().trim();
        opdaterSongFilterTitel();
        opdaterSongFilterArtist();
        opdaterSongFilterCategory();
        søg(søgtekst, mtc);
    }

    //Når man trykker på "hus" knappen så nulstilles søgningen
    void resetFilters(MyTunesController mtc) {
        søgtekst = "";
        mtc.searchTextField.clear();
        mtc.songsTable.getSelectionModel().clearSelection();
        opdaterSongFilterTitel();
        opdaterSongFilterArtist();
        opdaterSongFilterCategory();
    }

    protected void opdaterSongFilterTitel() {
        filtreredeSong.setPredicate(s -> {
            boolean songOk = (valgtSong == null) || s.getSongObjekt() == valgtSong;
            boolean titelOk = s.getTitle().toLowerCase().contains(søgtekst);
            return songOk && titelOk;
        });
    }

    protected void opdaterSongFilterArtist() {
        filtreredeSong.setPredicate(s -> {
            boolean songOk = (valgtSong == null) || s.getSongObjekt() == valgtSong;
            boolean artistOk = s.getArtist().toLowerCase().contains(søgtekst);
            return songOk && artistOk;
        });
    }

    protected void opdaterSongFilterCategory() {
        filtreredeSong.setPredicate(s -> {
            boolean songOk = (valgtSong == null) || s.getSongObjekt() == valgtSong;
            boolean categoryOk = s.getCategory().toLowerCase().contains(søgtekst);
            return songOk && categoryOk;
        });
    }

    protected boolean søg(String søgtekst, MyTunesController mtc) {
        for (Song s : mtc.songs) {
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

}
