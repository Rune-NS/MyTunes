module org.example.mytunes {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.media;
    requires jaudiotagger;


    opens org.example.mytunes to javafx.fxml;
    exports org.example.mytunes;
    exports org.example.mytunes.GUI;
    opens org.example.mytunes.GUI to javafx.fxml;
    exports org.example.mytunes.Logik;
    opens org.example.mytunes.Logik to javafx.fxml;
    exports org.example.mytunes.Lagring;
    opens org.example.mytunes.Lagring to javafx.fxml;
}