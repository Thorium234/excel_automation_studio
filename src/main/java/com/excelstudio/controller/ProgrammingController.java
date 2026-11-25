package com.excelstudio.controller;

import java.util.List;
import java.util.Locale;

import com.excelstudio.app.AppServices;
import com.excelstudio.model.TaskDifficulty;
import com.excelstudio.programming.Language;
import com.excelstudio.programming.ProgrammingExercise;
import com.excelstudio.programming.ProgrammingResult;
import com.excelstudio.programming.ProgrammingTestCase;
import com.excelstudio.programming.ProgrammingToolchain;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.util.StringConverter;

/**
 * Programming practice screen. Exercises are generated per language, compiled and
 * tested in a fresh workspace on a background thread.
 */
public class ProgrammingController {
    @FXML private ComboBox<Language> languageCombo;
    @FXML private ComboBox<TaskDifficulty> difficultyCombo;
    @FXML private Button generateButton;
    @FXML private Button runButton;
    @FXML private Label toolchainStatus;
    @FXML private Label exerciseTitle;
    @FXML private Label exerciseDescription;
    @FXML private Label workspaceLabel;
    @FXML private Label status;
    @FXML private Label feedback;
    @FXML private ListView<String> instructionsList;
    @FXML private ListView<String> testCaseList;
    @FXML private TextArea sourcePreview;
    @FXML private TextArea resultOutput;

    private AppServices services;
    private ProgrammingExercise currentExercise;
    private boolean running;

    @FXML
    private void initialize() {
        services = AppServices.get();

        languageCombo.setItems(FXCollections.observableArrayList(Language.values()));
        languageCombo.getSelectionModel().select(Language.JAVA);

        difficultyCombo.setItems(FXCollections.observableArrayList(TaskDifficulty.values()));
        difficultyCombo.setConverter(converter(TaskDifficulty.values(), TaskDifficulty::displayName));
        difficultyCombo.getSelectionModel().select(TaskDifficulty.BASIC);

        languageCombo.valueProperty().addListener((observable, oldValue, newValue) -> {
            updateToolchain();
            clearExercise();
        });
        difficultyCombo.valueProperty().addListener((observable, oldValue, newValue) -> clearExercise());

        instructionsList.setItems(FXCollections.observableArrayList());
        testCaseList.setItems(FXCollections.observableArrayList());
        sourcePreview.setEditable(false);
        resultOutput.setEditable(false);
        clearExercise();
        updateToolchain();
    }

    @FXML
    private void generateExercise() {
        if (running) {
            return;
        }
        Language language = languageCombo.getValue();
        TaskDifficulty difficulty = difficultyCombo.getValue();
        if (language == null || difficulty == null) {
            feedback.setText("Choose a language and a difficulty first.");
            return;
        }

        currentExercise = services.programmingGenerator().generate(language, difficulty);
        services.setCurrentTask(currentExercise.displayName());

        exerciseTitle.setText(currentExercise.title());
        exerciseDescription.setText(currentExercise.description());
        instructionsList.setItems(FXCollections.observableArrayList(currentExercise.instructions()));

        List<String> tests = currentExercise.testCases().stream()
                .map(ProgrammingController::describe)
                .toList();
        testCaseList.setItems(FXCollections.observableArrayList(tests));

        sourcePreview.setText(currentExercise.sourceCode());
        resultOutput.setText("Run the tests to compile and check the program.");
        workspaceLabel.setText("No workspace yet.");
        status.setText("Exercise generated. Run it to compile and test.");
        feedback.setText("");
        services.log().add("Generated programming exercise " + currentExercise.displayName());
        updateToolchain();
        updateButtons();
    }

    @FXML
    private void runExercise() {
        if (running) {
            return;
        }
        if (currentExercise == null) {
            generateExercise();
            if (currentExercise == null) {
                return;
            }
        }
        if (!ProgrammingToolchain.isAvailable(currentExercise.language())) {
            feedback.setText("This toolchain is not available: "
                    + ProgrammingToolchain.status(currentExercise.language()));
            return;
        }

        ProgrammingExercise exercise = currentExercise;
        running = true;
        status.setText("Compiling and running tests for " + exercise.title() + "...");
        resultOutput.setText("Running " + exercise.testCases().size() + " test case(s).");
        updateButtons();

        services.workers().submit(() -> {
            ProgrammingResult result = services.runProgramming(exercise);
            Platform.runLater(() -> showResult(result));
        });
    }

    private void showResult(ProgrammingResult result) {
        running = false;
        status.setText(result.passed()
                ? "PASSED - compilation and every test case succeeded."
                : "FAILED - the program did not satisfy every test case.");
        resultOutput.setText(result.summary());
        workspaceLabel.setText(result.directory() == null ? "No workspace."
                : result.directory().toAbsolutePath().toString());
        if (result.sourceFile() != null) {
            feedback.setText("Source: " + result.sourceFile().toAbsolutePath());
        }
        updateButtons();
    }

    @FXML
    private void refreshToolchain() {
        updateToolchain();
    }

    private void updateToolchain() {
        Language language = languageCombo.getValue();
        if (language == null) {
            toolchainStatus.setText("Choose a language.");
            return;
        }
        toolchainStatus.setText(ProgrammingToolchain.status(language));
        updateButtons();
    }

    private void clearExercise() {
        currentExercise = null;
        exerciseTitle.setText("No exercise generated");
        exerciseDescription.setText("Choose a language and difficulty, then generate an exercise.");
        instructionsList.setItems(FXCollections.observableArrayList());
        testCaseList.setItems(FXCollections.observableArrayList());
        sourcePreview.setText("");
        resultOutput.setText("");
        workspaceLabel.setText("No workspace yet.");
        status.setText("No exercise has been run.");
        updateButtons();
    }

    private void updateButtons() {
        Language language = languageCombo.getValue();
        boolean available = language != null && ProgrammingToolchain.isAvailable(language);
        generateButton.setDisable(running);
        runButton.setDisable(running || currentExercise == null || !available);
        languageCombo.setDisable(running);
        difficultyCombo.setDisable(running);
    }

    private static String describe(ProgrammingTestCase testCase) {
        return testCase.description() + "  (input: " + testCase.input().trim()
                + " -> expected: " + ProgrammingTestCase.normalize(testCase.expectedOutput()) + ")";
    }

    private static <T> StringConverter<T> converter(T[] values,
                                                    java.util.function.Function<T, String> display) {
        return new StringConverter<>() {
            @Override
            public String toString(T value) {
                return value == null ? "" : display.apply(value);
            }

            @Override
            public T fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }
                String wanted = text.trim().toLowerCase(Locale.ROOT);
                for (T value : values) {
                    if (display.apply(value).toLowerCase(Locale.ROOT).equals(wanted)) {
                        return value;
                    }
                }
                return null;
            }
        };
    }
}
