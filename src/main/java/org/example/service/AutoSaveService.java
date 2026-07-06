package org.example.service;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

/** Periodically calls a save callback on the JavaFX Application Thread. */
public class AutoSaveService {

    private Timeline timeline;
    private final Runnable saveCallback;

    public AutoSaveService(Runnable saveCallback) {
        this.saveCallback = saveCallback;
    }

    public void start(int intervalSeconds) {
        stop();
        timeline = new Timeline(new KeyFrame(
                Duration.seconds(intervalSeconds), e -> saveCallback.run()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    public void stop() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
    }

    public void restart(int intervalSeconds) {
        stop();
        start(intervalSeconds);
    }

    public boolean isRunning() {
        return timeline != null;
    }
}
