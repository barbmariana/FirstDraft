package org.example.service;

import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;

public class FileService {

    private static final File DOCUMENTS = new File(System.getProperty("user.home"), "Documents");

    private void setInitialDir(FileChooser chooser) {
        File dir = DOCUMENTS.exists() ? DOCUMENTS : new File(System.getProperty("user.home"));
        chooser.setInitialDirectory(dir);
    }

    public File showSaveDialog(Window owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Save Project");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("FirstDraft Project (*.fdraft)", "*.fdraft"),
                new FileChooser.ExtensionFilter("Final Draft XML (*.fdx)", "*.fdx")
        );
        chooser.setInitialFileName("untitled.fdraft");
        setInitialDir(chooser);
        return chooser.showSaveDialog(owner);
    }

    public File showOpenDialog(Window owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Open Project");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Writing Projects (*.fdraft, *.fdx)", "*.fdraft", "*.fdx"),
                new FileChooser.ExtensionFilter("FirstDraft Project (*.fdraft)", "*.fdraft"),
                new FileChooser.ExtensionFilter("Final Draft XML (*.fdx)", "*.fdx")
        );
        setInitialDir(chooser);
        return chooser.showOpenDialog(owner);
    }

    public File showExportDialog(Window owner, String description, String extension) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export as " + description);
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(description, extension));
        chooser.setInitialFileName("export" + extension.replace("*", ""));
        setInitialDir(chooser);
        return chooser.showSaveDialog(owner);
    }
}
