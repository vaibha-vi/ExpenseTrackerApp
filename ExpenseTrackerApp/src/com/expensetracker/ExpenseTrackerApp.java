package com.expensetracker;

import javafx.application.Application;
import javafx.collections.*;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.chart.PieChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

public class ExpenseTrackerApp extends Application {
    private final ObservableList<Expense> expenses = FXCollections.observableArrayList();
    private double monthlyLimit = 10000.0;

    @Override
    public void start(Stage stage) {
        stage.setTitle("✨ Expense Tracker");

        loadMonthlyLimit();

        DatePicker datePicker = new DatePicker();
        datePicker.setDayCellFactory(picker -> new DateCell() {
            @Override
            public void updateItem(java.time.LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                if (date.isAfter(java.time.LocalDate.now())) {
                    setDisable(true);
                    setStyle("-fx-background-color: #f0f0f0;");
                }
            }
        });

        ComboBox<String> categoryBox = new ComboBox<>();
        categoryBox.getItems().addAll("Food", "Travel", "Shopping", "Bills", "Other");

        TextField descField = new TextField();
        descField.setPromptText("Description");

        TextField amountField = new TextField();
        amountField.setPromptText("Amount");

        Button addBtn = new Button("Add");
        Button deleteBtn = new Button("Delete");
        Button summaryBtn = new Button("Summary");

        TableView<Expense> table = new TableView<>(expenses);
        TableColumn<Expense, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getDate()));

        TableColumn<Expense, String> categoryCol = new TableColumn<>("Category");
        categoryCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getCategory()));

        TableColumn<Expense, String> descCol = new TableColumn<>("Description");
        descCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(data.getValue().getDescription()));

        TableColumn<Expense, String> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(data -> new javafx.beans.property.SimpleStringProperty(String.valueOf(data.getValue().getAmount())));

        table.getColumns().addAll(dateCol, categoryCol, descCol, amountCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        Label totalLabel = new Label();
        updateTotal(totalLabel);

        expenses.addAll(ExpenseManager.loadExpenses());
        updateTotal(totalLabel);

        addBtn.setOnAction(e -> {
            if (datePicker.getValue() == null || categoryBox.getValue() == null ||
                    descField.getText().isEmpty() || amountField.getText().isEmpty()) {
                showAlert("Please fill all fields!");
                return;
            }

            if (datePicker.getValue().isAfter(java.time.LocalDate.now())) {
                showAlert("You cannot add expenses for a future date!");
                return;
            }

            try {
                double amount = Double.parseDouble(amountField.getText());
                Expense exp = new Expense(datePicker.getValue().toString(), categoryBox.getValue(),
                        descField.getText(), amount);
                expenses.add(exp);
                ExpenseManager.saveExpenses(expenses);
                updateTotal(totalLabel, true);
                datePicker.setValue(null);
                categoryBox.setValue(null);
                descField.clear();
                amountField.clear();
            } catch (NumberFormatException ex) {
                showAlert("Enter a valid amount!");
            }
        });

        deleteBtn.setOnAction(e -> {
            Expense selected = table.getSelectionModel().getSelectedItem();
            if (selected != null) {
                expenses.remove(selected);
                ExpenseManager.saveExpenses(expenses);
                updateTotal(totalLabel, false); // No alert when deleting
            } else {
                showAlert("Please select an expense to delete!");
            }
        });

        summaryBtn.setOnAction(e -> showSummaryWindow());

        TextField searchField = new TextField();
        searchField.setPromptText("Search Category");
        searchField.setPrefWidth(120);

        Button searchBtn = new Button("Search");
        Button clearBtn = new Button("Clear");

        searchBtn.setOnAction(e -> {
            String query = searchField.getText().trim().toLowerCase();
            if (query.isEmpty()) {
                showAlert("Please enter a category to search!");
                return;
            }

            ObservableList<Expense> filtered = expenses.filtered(
                    exp -> exp.getCategory().toLowerCase().contains(query)
            );
            table.setItems(filtered);
        });

        clearBtn.setOnAction(e -> {
            searchField.clear();
            table.setItems(expenses);
        });

        Label limitTextLabel = new Label("Monthly Limit (₹):");
        TextField limitField = new TextField();
        limitField.setPrefWidth(100);
        limitField.setText(String.valueOf(monthlyLimit));

        limitField.setOnAction(e -> updateLimit(limitField, totalLabel));
        limitField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) updateLimit(limitField, totalLabel);
        });

        HBox limitBox = new HBox(5, limitTextLabel, limitField);
        limitBox.setAlignment(Pos.CENTER_LEFT);

        HBox form = new HBox(10,
                datePicker, categoryBox, descField, amountField,
                addBtn, deleteBtn, summaryBtn,
                searchField, searchBtn, clearBtn,
                limitBox
        );

        form.setPadding(new Insets(10));
        form.setAlignment(Pos.CENTER);

        VBox root = new VBox(10, form, table, totalLabel);
        root.setPadding(new Insets(15));
        root.setStyle("-fx-background-color: #fdfdfd;");

        Scene scene = new Scene(root, 1100, 600);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

        stage.setScene(scene);
        stage.show();
    }

    private void updateTotal(Label label) {
        updateTotal(label, true);
    }

    private void updateTotal(Label label, boolean showAlert) {
        double total = expenses.stream().mapToDouble(Expense::getAmount).sum();
        label.setText(String.format("💰 Total: ₹%.2f / Limit: ₹%.2f", total, monthlyLimit));
        label.getStyleClass().add("total-label");

        if (monthlyLimit > 0) {
            if (total > monthlyLimit) {
                if (showAlert) {
                    showAlert(String.format("⚠️ You have exceeded your monthly limit of ₹%.2f!", monthlyLimit));
                }
                label.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            } else if (total > monthlyLimit * 0.8) {
                label.setStyle("-fx-text-fill: orange; -fx-font-weight: bold;");
            } else {
                label.setStyle("-fx-text-fill: black;");
            }
        }
    }

    private void saveMonthlyLimit() {
        try (PrintWriter writer = new PrintWriter("limit.txt")) {
            writer.println(monthlyLimit);
        } catch (IOException e) {
            System.out.println("Error saving limit: " + e.getMessage());
        }
    }

    private void loadMonthlyLimit() {
        File file = new File("limit.txt");
        if (file.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line = reader.readLine();
                if (line != null && !line.isEmpty()) {
                    monthlyLimit = Double.parseDouble(line);
                }
            } catch (IOException | NumberFormatException e) {
                System.out.println("Error loading limit: " + e.getMessage());
            }
        }
    }

    private void updateLimit(TextField limitField, Label totalLabel) {
        try {
            monthlyLimit = Double.parseDouble(limitField.getText());
            saveMonthlyLimit();
            updateTotal(totalLabel, false);
        } catch (NumberFormatException e) {
            showAlert("Please enter a valid number for Monthly Limit!");
        }
    }

    private void showSummaryWindow() {
        Map<String, Double> categoryTotals = expenses.stream()
                .collect(Collectors.groupingBy(Expense::getCategory, Collectors.summingDouble(Expense::getAmount)));

        if (categoryTotals.isEmpty()) {
            showAlert("No expenses to show in summary!");
            return;
        }

        ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
        categoryTotals.forEach((cat, amt) -> {
            String label = String.format("%s (₹%.2f)", cat, amt);
            pieData.add(new PieChart.Data(label, amt));
        });

        PieChart pieChart = new PieChart(pieData);
        pieChart.setTitle("Spending Summary by Category");

        for (PieChart.Data data : pieChart.getData()) {
            Tooltip tip = new Tooltip(
                    String.format("%s\n₹%.2f (%.1f%%)",
                            data.getName(),
                            data.getPieValue(),
                            (data.getPieValue() / categoryTotals.values().stream().mapToDouble(Double::doubleValue).sum()) * 100)
            );
            Tooltip.install(data.getNode(), tip);
        }

        double total = expenses.stream().mapToDouble(Expense::getAmount).sum();
        Label totalLabel = new Label(String.format("Total Spending: ₹%.2f", total));
        totalLabel.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 10;");

        VBox vbox = new VBox(10, pieChart, totalLabel);
        vbox.setAlignment(Pos.CENTER);
        vbox.setPadding(new Insets(15));

        Stage chartStage = new Stage();
        chartStage.setTitle("Expense Summary");
        chartStage.setScene(new Scene(vbox, 450, 400));
        chartStage.show();
    }

    private void showAlert(String message) {
        new Alert(Alert.AlertType.WARNING, message, ButtonType.OK).showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
