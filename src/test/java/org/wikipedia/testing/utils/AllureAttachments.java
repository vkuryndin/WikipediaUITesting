package org.wikipedia.testing.utils;

import io.qameta.allure.Allure;
import io.qameta.allure.AttachmentOptions;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class AllureAttachments {

    private AllureAttachments() {
    }

    static void saveFile(Path path, String contentType, FileWriter writer) {
        try {
            writer.write(path);
            attachFile(path, contentType);
        } catch (IOException | RuntimeException e) {
            System.err.println("Failed to save diagnostics " + path + ": " + e.getMessage());
        }
    }

    @FunctionalInterface
    interface FileWriter {
        void write(Path path) throws IOException;
    }

    private static void attachFile(Path path, String contentType) {
        try (InputStream input = Files.newInputStream(path)) {
            Allure.attachment(path.getFileName().toString(), contentType,
                    input, AttachmentOptions.empty());
        } catch (IOException | RuntimeException e) {
            System.err.println("Failed to attach diagnostics " + path + ": " + e.getMessage());
        }
    }
}
