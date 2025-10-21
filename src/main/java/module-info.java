module com.example.bthttp {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires org.jsoup;
    requires java.net.http;


    opens com.example.bthttp to javafx.fxml;
    exports com.example.bthttp;
}