package org.example.mytunes.Lagring;

import org.example.mytunes.GUI.MyTunesController;
import org.example.mytunes.Logik.Playlist;
import org.example.mytunes.Logik.Song;

import java.io.*;

public class Serialization {

    public void læs(MyTunesController mtc) throws IOException, ClassNotFoundException {
        //Finder filen som skal læses.
        FileInputStream fileInputStream = new FileInputStream("MyTunes.txt");
        ObjectInputStream objectInputStream = new ObjectInputStream(fileInputStream);
        //Trækker playlister og sange ud efter det antalet som vi gemte i filen efter vi havde skrvet alt ind.
        int antal = objectInputStream.readInt();
        for (int i = 0; i < antal; i++) {
            Playlist pl = (Playlist) objectInputStream.readObject();
            mtc.playlists.add(pl);
        }

        int antalSongs = objectInputStream.readInt();
        for (int i = 0; i < antalSongs; i++) {
            Song s = (Song) objectInputStream.readObject();
            mtc.songs.add(s);
        }

        System.out.println("Der er indlæst " + mtc.playlists.size() + " playlister.\n");
        System.out.println("Der er indlæst " + mtc.songs.size() + " songs.\n");

        objectInputStream.close();
    }

    public void gem(MyTunesController mtc) throws IOException {
        //Opratter en fil som man kan gemme playlister og snage i.
        FileOutputStream fileOutputStream = new FileOutputStream("MyTunes.txt");
        ObjectOutputStream objectOutputStream = new ObjectOutputStream(fileOutputStream);

        //ligger sangene ned i filen, og udskriv antal poster til filen - så står det i filen hvor mange poster der skal læses ind.
        objectOutputStream.writeInt(mtc.playlists.size());
        for (Playlist pl : mtc.playlists) {
            objectOutputStream.writeObject(pl);
            System.out.println(pl);
        }
        System.out.println("Der er udskrevet " + mtc.playlists.size() + " poster.\n");

        objectOutputStream.writeInt(mtc.songs.size());
        for (Song s : mtc.songs) {
            objectOutputStream.writeObject(s);
            System.out.println(s);
        }
        System.out.println("Der er udskrevet " + mtc.songs.size() + " poster.\n");

        objectOutputStream.flush();
        objectOutputStream.close();
    }
}