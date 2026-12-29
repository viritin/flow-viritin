package org.vaadin.firitin.fields.localized;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * A piece of admin-entered content available in several languages, keyed by
 * language code ("fi", "en", "sv"). Persisted as a single jsonb column
 * (serialized as a bare {@code {"fi":"...","en":"..."}} object via Jackson).
 */
public class TranslatedText {

    private final Map<String, String> values;

    public TranslatedText() {
        this.values = new HashMap<>();
    }

    @JsonCreator
    public TranslatedText(Map<String, String> values) {
        this.values = values != null ? new HashMap<>(values) : new HashMap<>();
    }

    @JsonValue
    Map<String, String> values() {
        return values;
    }

    /** Text for a locale, with fallback: requested language → default → any non-blank → "". */
    public String get(Locale locale) {
        if (locale != null) {
            String v = values.get(locale.getLanguage());
            if (isPresent(v)) {
                return v;
            }
        }
        String def = values.get(Locale.ENGLISH.getLanguage());
        if (isPresent(def)) {
            return def;
        }
        return values.values().stream().filter(TranslatedText::isPresent).findFirst().orElse("");
    }

    /** The exact text stored for a language (no fallback), or "" if none. */
    public String getExact(String language) {
        return values.getOrDefault(language, "");
    }

    public void put(String language, String text) {
        if (text == null || text.isBlank()) {
            values.remove(language);
        } else {
            values.put(language, text);
        }
    }

    public boolean isBlank() {
        return values.values().stream().noneMatch(TranslatedText::isPresent);
    }

    private static boolean isPresent(String s) {
        return s != null && !s.isBlank();
    }
}
