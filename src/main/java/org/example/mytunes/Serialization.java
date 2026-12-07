package org.example.mytunes;

import java.io.*;

public class Serialization {

    public void læs(MyTunesController mtc) throws IOException, ClassNotFoundException {
        FileInputStream fileInputStream = new FileInputStream("MyTunes.txt");
        ObjectInputStream objectInputStream = new ObjectInputStream(fileInputStream);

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
        FileOutputStream fileOutputStream = new FileOutputStream("MyTunes.txt");
        ObjectOutputStream objectOutputStream = new ObjectOutputStream(fileOutputStream);

        // Udskriv først antal poster til filen - så står det i filen hvor mange poster der skal læses ind.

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
