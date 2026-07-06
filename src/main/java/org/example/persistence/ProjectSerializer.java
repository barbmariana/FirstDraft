package org.example.persistence;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.example.model.NovelProject;
import org.example.model.ProjectType;
import org.example.model.ScreenplayProject;

import java.io.File;
import java.io.IOException;
import java.util.Map;

public class ProjectSerializer {

    private final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    public ProjectType detectType(File file) throws IOException {
        Map<String, Object> raw = mapper.readValue(file, new TypeReference<>() {});
        Object typeVal = raw.get("type");
        if (typeVal == null) return ProjectType.SCREENPLAY;
        return ProjectType.valueOf(typeVal.toString());
    }

    public Object load(File file, ProjectType type) throws IOException {
        return switch (type) {
            case NOVEL      -> mapper.readValue(file, NovelProject.class);
            case SCREENPLAY -> mapper.readValue(file, ScreenplayProject.class);
        };
    }

    public void save(Object project, File file) throws IOException {
        mapper.writeValue(file, project);
    }
}
