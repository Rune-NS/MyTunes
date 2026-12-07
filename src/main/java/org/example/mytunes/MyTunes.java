package org.example.mytunes;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class MyTunes extends Application {

    FXMLLoader fxmlLoader = new FXMLLoader();

    @Override
    public void start(Stage stage) throws IOException {
        fxmlLoader = new FXMLLoader(MyTunes.class.getResource("MyTunes.fxml"));
        Scene scene = new Scene(fxmlLoader.load());
        stage.setTitle("MyTunes");
        stage.setScene(scene);
        stage.show();
    }

    //Når programmet lukkes gøre gem metoden fra controlleren som gemmer sange og playlister.
    public void stop() throws IOException {
        MyTunesController mtc = fxmlLoader.getController();
        mtc.gem();
    }
}