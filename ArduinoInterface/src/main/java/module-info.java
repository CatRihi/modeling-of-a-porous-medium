module org.example.arduinointerface {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;

    requires org.controlsfx.controls;
    requires net.synedra.validatorfx;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.bootstrapfx.core;
    requires eu.hansolo.tilesfx;
    requires java.desktop;
    requires javafx.graphics;
    requires java.sql;
    requires com.fazecast.jSerialComm;
    requires javafx.base;

    opens org.example.arduinointerface to javafx.fxml;
    exports org.example.arduinointerface;
}