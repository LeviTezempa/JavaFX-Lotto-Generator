package application;

import java.util.Hashtable;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class Main extends Application {

    private static final int MAX_RUNS_PER_SESSION = 5;

    private final LottoDao dao = new LottoDao();
    private final Hashtable<Integer, String> runResults = new Hashtable<>();
    private int completedRuns = 0;

    @Override
    public void start(Stage primaryStage) {
        // Header
        Label titleLabel = new Label("JavaFX Lotto Number Generator");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1b365d;");

        Label subtitleLabel = new Label("Quick-Pick Lottery Simulator (Range: 0 - 100 | Max 5 Runs)");
        subtitleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #555555;");

        // Input Form Grid
        GridPane inputGrid = new GridPane();
        inputGrid.setHgap(12);
        inputGrid.setVgap(10);
        inputGrid.setAlignment(Pos.CENTER);

        TextField txtMin = new TextField();
        txtMin.setPromptText("0 - 100");
        txtMin.setPrefWidth(180);

        TextField txtMax = new TextField();
        txtMax.setPromptText("0 - 100");
        txtMax.setPrefWidth(180);

        TextField txtQuantity = new TextField();
        txtQuantity.setPromptText("e.g: 6");
        txtQuantity.setPrefWidth(180);

        inputGrid.add(new Label("Minimum Number:"), 0, 0);
        inputGrid.add(txtMin, 1, 0);

        inputGrid.add(new Label("Maximum Number:"), 0, 1);
        inputGrid.add(txtMax, 1, 1);

        inputGrid.add(new Label("Quantity of Balls:"), 0, 2);
        inputGrid.add(txtQuantity, 1, 2);

        // Generate Button
        Button btnGenerate = new Button("Generate Lotto Numbers");
        btnGenerate.setPrefWidth(260);
        btnGenerate.setPrefHeight(36);
        btnGenerate.setStyle("-fx-background-color: #1b365d; -fx-text-fill: white; -fx-font-weight: bold;");

        // Latest Result Section
        Label lblLatestHeader = new Label("Latest Result:");
        lblLatestHeader.setStyle("-fx-font-weight: bold;");

        Label lblLatestResult = new Label("No draw completed yet.");
        lblLatestResult.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1e8449; " +
                                 "-fx-background-color: #eafaf1; -fx-padding: 10; -fx-border-color: #a9dfbf; -fx-border-radius: 4;");
        lblLatestResult.setMaxWidth(Double.MAX_VALUE);
        lblLatestResult.setAlignment(Pos.CENTER);

        // Run History Section
        Label lblHistoryHeader = new Label("Run History (Current Session - Stored in Hashtable):");
        lblHistoryHeader.setStyle("-fx-font-weight: bold;");

        TextArea txtHistory = new TextArea();
        txtHistory.setEditable(false);
        txtHistory.setPrefHeight(150);
        txtHistory.setPromptText("Completed runs (up to 5) will appear here...");

        // Status Message Area
        Label lblStatus = new Label("Status: Ready. Enter parameters and click Generate.");
        lblStatus.setWrapText(true);
        lblStatus.setStyle("-fx-text-fill: #2c3e50;");

        // Button Action Handler
        btnGenerate.setOnAction(e -> {
            if (completedRuns >= MAX_RUNS_PER_SESSION) {
                lblStatus.setStyle("-fx-text-fill: #c0392b; -fx-font-weight: bold;");
                lblStatus.setText("Status: Maximum limit of 5 runs reached for this session. Restart the app for a new session.");
                btnGenerate.setDisable(true);
                return;
            }

            String minStr = txtMin.getText().trim();
            String maxStr = txtMax.getText().trim();
            String qtyStr = txtQuantity.getText().trim();

            if (minStr.isEmpty() || maxStr.isEmpty() || qtyStr.isEmpty()) {
                lblStatus.setStyle("-fx-text-fill: #c0392b;");
                lblStatus.setText("Status: Validation Error - All fields are required.");
                return;
            }

            int min, max, quantity;
            try {
                min = Integer.parseInt(minStr);
                max = Integer.parseInt(maxStr);
                quantity = Integer.parseInt(qtyStr);
            } catch (NumberFormatException ex) {
                lblStatus.setStyle("-fx-text-fill: #c0392b;");
                lblStatus.setText("Status: Validation Error - Minimum, Maximum, and Quantity must be whole numbers.");
                return;
            }


            if (min < 0 || min > 100 || max < 0 || max > 100) {
                lblStatus.setStyle("-fx-text-fill: #c0392b;");
                lblStatus.setText("Status: Validation Error - Minimum and Maximum must be between 0 and 100.");
                return;
            }

            if (min > max) {
                lblStatus.setStyle("-fx-text-fill: #c0392b;");
                lblStatus.setText("Status: Validation Error - Minimum cannot be greater than Maximum.");
                return;
            }

            if (quantity <= 0) {
                lblStatus.setStyle("-fx-text-fill: #c0392b;");
                lblStatus.setText("Status: Validation Error - Quantity must be a positive whole number.");
                return;
            }

            int availableValues = (max - min) + 1;
            if (quantity > availableValues) {
                lblStatus.setStyle("-fx-text-fill: #c0392b;");
                lblStatus.setText("Status: Validation Error - Quantity (" + quantity + ") exceeds available unique values (" + availableValues + ") in range " + min + "-" + max + ".");
                return;
            }

            // Disable button while worker thread runs
            btnGenerate.setDisable(true);
            lblStatus.setStyle("-fx-text-fill: #2980b9;");
            lblStatus.setText("Status: Generating numbers and saving to database...");

            // Execute Runnable in a background Thread
            LottoDrawTask task = new LottoDrawTask(min, max, quantity, dao, new LottoDrawTask.DrawCallback() {
                @Override
                public void onSuccess(int dbRunId, String formattedNumbers) {
                    completedRuns++;
                    runResults.put(completedRuns, formattedNumbers);

                    lblLatestResult.setText(formattedNumbers);

                    // Refresh session history display from Hashtable
                    StringBuilder historyBuilder = new StringBuilder();
                    for (int i = 1; i <= completedRuns; i++) {
                        historyBuilder.append("Run #").append(i)
                                      .append(" (DB ID: ").append(dbRunId).append("): ")
                                      .append(runResults.get(i)).append("\n");
                    }
                    txtHistory.setText(historyBuilder.toString());

                    if (completedRuns >= MAX_RUNS_PER_SESSION) {
                        lblStatus.setStyle("-fx-text-fill: #1e8449; -fx-font-weight: bold;");
                        lblStatus.setText("Status: Saved Draw #" + completedRuns + " (DB ID " + dbRunId + "). Session limit of 5 runs reached.");
                        btnGenerate.setDisable(true);
                    } else {
                        lblStatus.setStyle("-fx-text-fill: #1e8449;");
                        lblStatus.setText("Status: Saved Draw #" + completedRuns + " (DB ID " + dbRunId + ") successfully! (" + (MAX_RUNS_PER_SESSION - completedRuns) + " runs remaining)");
                        btnGenerate.setDisable(false);
                    }
                }

                @Override
                public void onError(String errorMessage) {
                    // Run is NOT counted if database save fails
                    lblStatus.setStyle("-fx-text-fill: #c0392b;");
                    lblStatus.setText("Status: " + errorMessage);
                    btnGenerate.setDisable(false);
                }
            });

            Thread workerThread = new Thread(task);
            workerThread.setDaemon(true);
            workerThread.start();
        });

        // Assemble main Layout
        VBox root = new VBox(12,
                titleLabel,
                subtitleLabel,
                new Separator(),
                inputGrid,
                btnGenerate,
                lblLatestHeader,
                lblLatestResult,
                lblHistoryHeader,
                txtHistory,
                lblStatus
        );
        root.setAlignment(Pos.TOP_CENTER);
        root.setPadding(new Insets(20, 25, 20, 25));
        root.setStyle("-fx-background-color: #f8f9fa;");

        Scene scene = new Scene(root, 480, 560);
        primaryStage.setTitle("JavaFX Lotto Number Generator");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
