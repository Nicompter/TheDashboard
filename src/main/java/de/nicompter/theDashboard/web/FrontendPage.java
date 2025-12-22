package de.nicompter.theDashboard.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public final class FrontendPage {
    private static final String TEMPLATE_RESOURCE = "/frontend.html";
    private static volatile String cachedTemplate;

    private FrontendPage() {
    }

    public static String get(String lang) {
        String normalizedLang = normalizeLanguage(lang);
        return loadTemplate().replace("__LANG__", normalizedLang);
    }

    private static String loadTemplate() {
        String existing = cachedTemplate;
        if (existing != null) {
            return existing;
        }

        synchronized (FrontendPage.class) {
            existing = cachedTemplate;
            if (existing != null) {
                return existing;
            }

            try (InputStream in = FrontendPage.class.getResourceAsStream(TEMPLATE_RESOURCE)) {
                if (in == null) {
                    throw new IllegalStateException("Missing resource: " + TEMPLATE_RESOURCE);
                }
                existing = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                cachedTemplate = existing;
                return existing;
            } catch (IOException e) {
                throw new IllegalStateException("Failed to read resource: " + TEMPLATE_RESOURCE, e);
            }
        }
    }

    private static String normalizeLanguage(String lang) {
        if (lang == null || lang.isBlank()) {
            return "de";
        }
        String trimmed = lang.trim().toLowerCase();
        if (trimmed.length() > 10) {
            trimmed = trimmed.substring(0, 10);
        }
        return trimmed;
    }
}
