package com.flashcampaign.catalog.common.config;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;

/**
 * Opens the API directory in the default browser for local development.
 * This is disabled unless the local profile explicitly enables it.
 */
@Slf4j
@Component
public class ApiIndexBrowserLauncher {

    @Value("${flashcampaign.api-index.auto-open:false}")
    private boolean autoOpen;

    @Value("${server.port:8081}")
    private int serverPort;

    @EventListener(ApplicationReadyEvent.class)
    public void openApiDirectory() {
        if (!autoOpen) {
            return;
        }

        if (!Desktop.isDesktopSupported()) {
            log.info("Desktop browsing is unavailable; open the API directory manually at http://localhost:{}/",
                    serverPort);
            return;
        }

        try {
            Desktop.getDesktop().browse(URI.create("http://localhost:" + serverPort + "/"));
            log.info("Opened FlashCampaign API directory in the default browser.");
        } catch (IOException | RuntimeException exception) {
            log.warn("Could not open the API directory automatically. Open http://localhost:{}/ manually.",
                    serverPort, exception);
        }
    }
}
