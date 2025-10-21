package com.example.bthttp;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class JavaFX extends Application {
    private TextField urlField;
    private ComboBox<String> methodCombo;
    private TextArea postBodyArea;
    private Button sendButton;
    private WebView webView;
    private TextArea analysisArea;
    private TableView<Map.Entry<String, List<String>>> headersTable;
    private HttpClient httpClient;

    @Override
    public void start(Stage primaryStage) {
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.ALWAYS)
                .build();

        // Top controls
        urlField = new TextField("https://");
        urlField.setPrefWidth(600);
        urlField.setPromptText("Enter URL here...");
        urlField.getStyleClass().add("url-field");

        methodCombo = new ComboBox<>();
        methodCombo.getItems().addAll("GET", "POST", "HEAD");
        methodCombo.setValue("GET");
        methodCombo.getStyleClass().add("method-combo");

        postBodyArea = new TextArea();
        postBodyArea.setPromptText("POST body (chỉ dùng khi method = POST)");
        postBodyArea.setPrefRowCount(4);
        postBodyArea.getStyleClass().add("post-body-area");

        sendButton = new Button("Send Request");
        sendButton.getStyleClass().add("send-button");

        Label urlLabel = new Label("URL:");
        urlLabel.getStyleClass().add("label-title");
        Label methodLabel = new Label("Method:");
        methodLabel.getStyleClass().add("label-title");

        HBox controls = new HBox(10, urlLabel, urlField, methodLabel, methodCombo, sendButton);
        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(15));
        controls.getStyleClass().add("controls-box");
        HBox.setHgrow(urlField, Priority.ALWAYS);

        // WebView
        webView = new WebView();
        WebEngine engine = webView.getEngine();
        webView.getStyleClass().add("web-view");

        // Analysis area
        analysisArea = new TextArea();
        analysisArea.setEditable(false);
        analysisArea.setPrefRowCount(6);
        analysisArea.setWrapText(true);
        analysisArea.getStyleClass().add("analysis-area");

        // Headers table
        headersTable = new TableView<>();
        headersTable.getStyleClass().add("headers-table");

        TableColumn<Map.Entry<String, List<String>>, String> nameCol = new TableColumn<>("Header");
        nameCol.setCellValueFactory(param -> new javafx.beans.property.SimpleStringProperty(param.getValue().getKey()));
        nameCol.getStyleClass().add("table-column");

        TableColumn<Map.Entry<String, List<String>>, String> valueCol = new TableColumn<>("Value");
        valueCol.setCellValueFactory(param -> new javafx.beans.property.SimpleStringProperty(String.join(", ", param.getValue().getValue())));
        valueCol.getStyleClass().add("table-column");

        headersTable.getColumns().addAll(nameCol, valueCol);
        headersTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // Labels với style
        Label analysisLabel = new Label("📊 Analysis / Thông tin trang");
        analysisLabel.getStyleClass().add("section-label");

        Label renderLabel = new Label("🌐 Page Render / Hiển thị trang");
        renderLabel.getStyleClass().add("section-label");

        Label headersLabel = new Label("📋 Response Headers");
        headersLabel.getStyleClass().add("section-label");

        // Layout
        VBox left = new VBox(12, controls, postBodyArea, analysisLabel, analysisArea);
        left.setPadding(new Insets(15));
        left.setPrefWidth(450);
        left.getStyleClass().add("left-panel");
        VBox.setVgrow(analysisArea, Priority.ALWAYS);

        VBox right = new VBox(12, renderLabel, webView, headersLabel, headersTable);
        right.setPadding(new Insets(15));
        right.getStyleClass().add("right-panel");
        VBox.setVgrow(webView, Priority.ALWAYS);
        VBox.setVgrow(headersTable, Priority.ALWAYS);

        SplitPane split = new SplitPane(left, right);
        split.setDividerPositions(0.38);
        split.getStyleClass().add("split-pane");

        Scene scene = new Scene(split, 1200, 750);

        // Apply CSS
        String css = getClass().getResource("/styles.css") != null
                ? getClass().getResource("/styles.css").toExternalForm()
                : createInlineCSS();
        scene.getStylesheets().add("data:text/css," + java.net.URLEncoder.encode(createInlineCSS(), java.nio.charset.StandardCharsets.UTF_8));

        primaryStage.setScene(scene);
        primaryStage.setTitle("Modern JavaFX Browser");
        primaryStage.show();

        // Event handlers
        sendButton.setOnAction(e -> doRequest());
        urlField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) doRequest();
        });
        methodCombo.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) doRequest();
        });
    }

    private String createInlineCSS() {
        return """
            .root {
                -fx-font-family: 'Segoe UI', 'Roboto', sans-serif;
                -fx-background-color: #f5f7fa;
            }
            
            .controls-box {
                -fx-background-color: linear-gradient(to bottom, #ffffff, #f8f9fb);
                -fx-background-radius: 8px;
                -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 8, 0, 0, 2);
            }
            
            .label-title {
                -fx-font-weight: bold;
                -fx-text-fill: #2c3e50;
                -fx-font-size: 13px;
            }
            
            .section-label {
                -fx-font-weight: bold;
                -fx-text-fill: #34495e;
                -fx-font-size: 14px;
                -fx-padding: 5 0 5 0;
            }
            
            .url-field {
                -fx-background-color: white;
                -fx-background-radius: 6px;
                -fx-border-color: #cbd5e0;
                -fx-border-radius: 6px;
                -fx-border-width: 1.5px;
                -fx-padding: 8px 12px;
                -fx-font-size: 13px;
            }
            
            .url-field:focused {
                -fx-border-color: #4a90e2;
                -fx-effect: dropshadow(gaussian, rgba(74,144,226,0.3), 6, 0, 0, 0);
            }
            
            .method-combo {
                -fx-background-color: white;
                -fx-background-radius: 6px;
                -fx-border-color: #cbd5e0;
                -fx-border-radius: 6px;
                -fx-border-width: 1.5px;
            }
            
            .method-combo:focused {
                -fx-border-color: #4a90e2;
            }
            
            .send-button {
                -fx-background-color: linear-gradient(to bottom, #4a90e2, #357abd);
                -fx-text-fill: white;
                -fx-font-weight: bold;
                -fx-font-size: 13px;
                -fx-background-radius: 6px;
                -fx-padding: 10px 24px;
                -fx-cursor: hand;
                -fx-effect: dropshadow(gaussian, rgba(74,144,226,0.4), 6, 0, 0, 2);
            }
            
            .send-button:hover {
                -fx-background-color: linear-gradient(to bottom, #5ba3f5, #4a90e2);
                -fx-effect: dropshadow(gaussian, rgba(74,144,226,0.6), 8, 0, 0, 3);
            }
            
            .send-button:pressed {
                -fx-background-color: linear-gradient(to bottom, #357abd, #2868a8);
                -fx-effect: dropshadow(gaussian, rgba(74,144,226,0.3), 4, 0, 0, 1);
            }
            
            .post-body-area {
                -fx-background-color: white;
                -fx-border-color: #cbd5e0;
                -fx-border-radius: 6px;
                -fx-background-radius: 6px;
                -fx-border-width: 1.5px;
                -fx-padding: 8px;
                -fx-font-family: 'Consolas', 'Monaco', monospace;
                -fx-font-size: 12px;
            }
            
            .post-body-area:focused {
                -fx-border-color: #4a90e2;
            }
            
            .analysis-area {
                -fx-background-color: #2d3748;
                -fx-text-fill: #e2e8f0;
                -fx-border-color: #4a5568;
                -fx-border-radius: 6px;
                -fx-background-radius: 6px;
                -fx-border-width: 1.5px;
                -fx-padding: 12px;
                -fx-font-family: 'Consolas', 'Monaco', monospace;
                -fx-font-size: 12px;
            }
            
            .headers-table {
                -fx-background-color: white;
                -fx-border-color: #cbd5e0;
                -fx-border-radius: 6px;
                -fx-background-radius: 6px;
                -fx-border-width: 1.5px;
            }
            
            .headers-table .column-header {
                -fx-background-color: linear-gradient(to bottom, #f7fafc, #edf2f7);
                -fx-font-weight: bold;
                -fx-text-fill: #2d3748;
                -fx-border-color: #cbd5e0;
            }
            
            .headers-table .table-row-cell {
                -fx-background-color: white;
            }
            
            .headers-table .table-row-cell:odd {
                -fx-background-color: #f7fafc;
            }
            
            .headers-table .table-row-cell:selected {
                -fx-background-color: #bee3f8;
            }
            
            .headers-table .table-cell {
                -fx-padding: 8px;
                -fx-font-size: 12px;
            }
            
            .left-panel, .right-panel {
                -fx-background-color: #ffffff;
                -fx-background-radius: 8px;
                -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.08), 10, 0, 0, 2);
            }
            
            .split-pane {
                -fx-background-color: #f5f7fa;
            }
            
            .split-pane .split-pane-divider {
                -fx-background-color: #cbd5e0;
                -fx-padding: 0 1 0 1;
            }
            
            .web-view {
                -fx-border-color: #cbd5e0;
                -fx-border-radius: 6px;
                -fx-border-width: 1.5px;
            }
            
            .text-input {
                -fx-prompt-text-fill: #a0aec0;
            }
            """;
    }

    private void doRequest() {
        String url = urlField.getText().trim();
        if (url.isEmpty()) {
            showAlert("Vui lòng nhập URL / Please enter a URL");
            return;
        }
        // Ensure valid protocol
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
            urlField.setText(url);
        }
        final String finalUrl = url;
        String method = methodCombo.getValue();
        String body = postBodyArea.getText();
        analysisArea.setText("Đang gửi yêu cầu... / Sending request...");
        headersTable.getItems().clear();
        webView.getEngine().loadContent("<html><body style='font-family:sans-serif; text-align:center; margin-top:40px;'>Loading...</body></html>");
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                try {
                    HttpRequest.Builder rb = HttpRequest.newBuilder()
                            .uri(URI.create(finalUrl))
                            .timeout(Duration.ofSeconds(15));
                    switch (method) {
                        case "GET" -> rb.GET();
                        case "POST" -> {
                            String postBody = (body != null && !body.trim().isEmpty()) ? body.trim() : "";
                            rb.POST(HttpRequest.BodyPublishers.ofString(postBody));
                        }
                        case "HEAD" -> rb.method("HEAD", HttpRequest.BodyPublishers.noBody());
                    }
                    HttpRequest request = rb.build();
                    if (method.equals("HEAD")) {
                        HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
                        Map<String, List<String>> headers = response.headers().map();
                        Platform.runLater(() -> {
                            headersTable.getItems().setAll(headers.entrySet());
                            analysisArea.setText(headerSummary(headers, response.statusCode()));
                            webView.getEngine().loadContent("<html><body style='font-family:sans-serif; color:gray;'>HEAD request completed.</body></html>");
                        });
                    } else {
                        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                        String content = response.body() == null ? "" : response.body();
                        Map<String, List<String>> headers = response.headers().map();
                        // Safe parsing with Jsoup
                        Document doc = Jsoup.parse(content);
                        int length = content.length();
                        long pCount = doc.select("p").size();
                        long divCount = doc.select("div").size();
                        long spanCount = doc.select("span").size();
                        long imgCount = doc.select("img").size();
                        String analysis = String.format(
                                "URL: %s\nStatus: %d\nLength: %d chars\n<p>: %d\n<div>: %d\n<span>: %d\n<img>: %d\n\nHeaders:\n%s",
                                finalUrl, response.statusCode(), length, pCount, divCount, spanCount, imgCount,
                                headers.entrySet().stream()
                                        .map(e -> e.getKey() + ": " + String.join(", ", e.getValue()))
                                        .collect(Collectors.joining("\n"))
                        );
                        Platform.runLater(() -> {
                            analysisArea.setText(analysis);
                            headersTable.getItems().setAll(headers.entrySet());
                            webView.getEngine().loadContent(content);
                        });
                    }
                } catch (Exception ex) {
                    String msg = "Lỗi khi gửi yêu cầu:\n" + ex.getMessage();
                    Platform.runLater(() -> {
                        analysisArea.setText(msg);
                        showAlert(msg);
                        webView.getEngine().loadContent("<html><body style='color:red;'>" + msg + "</body></html>");
                    });
                }
                return null;
            }
        };
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    private String headerSummary(Map<String, List<String>> headers, int status) {
        StringBuilder sb = new StringBuilder("HEAD Response Headers:\n\n");
        sb.append(String.format("Status: %d\n\n", status));
        headers.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> sb.append(e.getKey()).append(": ").append(String.join(", ", e.getValue())).append("\n"));
        return sb.toString();
    }

    private void showAlert(String text) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle("Thông báo / Notification");
        a.setHeaderText(null);
        a.setContentText(text);
        a.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}