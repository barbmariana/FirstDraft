package org.example.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ChoiceBox;
import javafx.stage.Stage;
import org.example.model.Chapter;
import org.example.model.NovelProject;
import org.example.model.ProjectType;
import org.example.model.ScreenplayProject;
import org.example.persistence.FdxSerializer;
import org.example.persistence.ProjectSerializer;
import org.example.service.FileService;

import java.io.File;
import java.util.ArrayList;

public class WelcomeController {

    @FXML private ChoiceBox<String> scriptTypeChoice;

    @FXML
    public void initialize() {
        scriptTypeChoice.getItems().addAll(
                "Feature Film", "TV - One Hour", "TV - Sitcom", "Stage Play");
        scriptTypeChoice.setValue("Feature Film");
    }

    @FXML
    private void onNewNovel() {
        NovelProject project = new NovelProject();
        project.setTitle("Untitled Novel");
        project.setAuthor("");
        project.setChapters(new ArrayList<>());
        project.getChapters().add(new Chapter("Chapter 1", "", new ArrayList<>()));
        openMainWindow(ProjectType.NOVEL, project, project.getTitle());
    }

    @FXML
    private void onNewScreenplay() {
        ScreenplayProject project = new ScreenplayProject();
        project.setTitle("Untitled Screenplay");
        project.setAuthor("");
        project.setScriptType(scriptTypeChoice.getValue());
        project.setElements(new ArrayList<>());
        openMainWindow(ProjectType.SCREENPLAY, project, project.getTitle());
    }

    @FXML
    private void onOpenProject() {
        Stage owner = (Stage) scriptTypeChoice.getScene().getWindow();
        FileService fileService = new FileService();
        File file = fileService.showOpenDialog(owner);
        if (file == null) return;
        try {
            Object project;
            ProjectType type;
            if (file.getName().endsWith(".fdx")) {
                project = new FdxSerializer().load(file);
                type = ProjectType.SCREENPLAY;
            } else {
                ProjectSerializer serializer = new ProjectSerializer();
                type = serializer.detectType(file);
                project = serializer.load(file, type);
            }
            String title = type == ProjectType.NOVEL
                    ? ((NovelProject) project).getTitle()
                    : ((ScreenplayProject) project).getTitle();
            openMainWindow(type, project, title);
        } catch (Exception e) {
            showError("Could not open project: " + e.getMessage());
        }
    }

    private void openMainWindow(ProjectType type, Object project, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/org/example/main.fxml"));
            Scene scene = new Scene(loader.load(), 1200, 800);
            scene.getStylesheets().add(
                    getClass().getResource("/org/example/styles/app.css").toExternalForm());
            scene.getStylesheets().add(
                    getClass().getResource("/org/example/styles/screenplay.css").toExternalForm());

            MainWindowController controller = loader.getController();
            controller.setup(type, project);

            Stage stage = new Stage();
            stage.setTitle("FirstDraft — " + title);
            stage.setScene(scene);
            stage.setOnCloseRequest(controller::handleCloseRequest);
            stage.show();

            ((Stage) scriptTypeChoice.getScene().getWindow()).close();
        } catch (Exception e) {
            e.printStackTrace();
            showError("Failed to open editor: " + e.getMessage());
        }
    }

    private void showError(String message) {
        new Alert(Alert.AlertType.ERROR, message).showAndWait();
    }
}
