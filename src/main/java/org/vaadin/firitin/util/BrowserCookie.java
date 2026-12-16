package org.vaadin.firitin.util;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.HasValue.ValueChangeEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.page.Page;

/**
 * A helper that provides access to browser cookies.
 *
 * @author Matti Tahvonen
 */
public class BrowserCookie {

    public interface Callback {

        void onValueDetected(String value);
    }

    public static void setCookie(String key, String value) {
        setCookie(key, value, "/");
    }

    public static void setCookie(String key, String value, LocalDateTime expirationTime) {
        writeCookie(key, value, null, expirationTime);
    }

    public static void setCookie(String key, String value, String path, LocalDateTime expirationTime) {
        writeCookie(key, value, path, expirationTime);
    }

    public static void setCookie(String key, String value, String path) {
        writeCookie(key, value, path, null);
    }

    /**
     * Writes the cookie. The key, value and attributes are passed to the
     * browser as parameters, never as part of the JavaScript source, so they
     * can not inject script.
     */
    private static void writeCookie(String key, String value, String path, LocalDateTime expirationTime) {
        StringBuilder attributes = new StringBuilder();
        if (path != null) {
            attributes.append("; path=").append(path);
        }
        if (expirationTime != null) {
            attributes.append("; expires=").append(toCookieGMTDate(expirationTime));
        }
        getPage().executeJs("document.cookie = $0 + '=' + $1 + $2;", key, value, attributes.toString());
    }

    private static Page getPage() {
        return getUI().getPage();
    }

    private static UI getUI() {
        UI current = UI.getCurrent();
        Objects.requireNonNull(current, "UI.getCurrent() shouldn't return null when executing this method!");
        return current;
    }

    private static String toCookieGMTDate(LocalDateTime expirationTime) {
        ZonedDateTime zdt = ZonedDateTime.of(expirationTime, ZoneOffset.UTC);
        return zdt.format(DateTimeFormatter.RFC_1123_DATE_TIME);
    }

    public static void detectCookieValue(String key, final Callback callback) {
        getUI().getElement().executeJs("""
                        const keyEq = $0 + '=';
                        for (let c of document.cookie.split(';')) {
                          c = c.trimStart();
                          if (c.startsWith(keyEq)) {
                            return c.substring(keyEq.length);
                          }
                        }
                        return '';""", key)
                .then(String.class, callback::onValueDetected);
    }

    /**
     *
     * Binds a HasValue&lt;V&gt; to a cookie that lives for a month. The cookies
     * value is updated via a ValueChangeListener.
     *
     * @param <V> The value-type of the HasValue&lt;&gt;
     * @param <E> the type of the value change event fired by field
     * @param field The HasValue&lt;V&gt; that gets bound.
     * @param name The name of the cookie
     * @param cb A BrowserCookie.Callback that gets called with the actual value
     * of the cookie. The value is guaranteed to be not null.
     *
     * @throws IllegalArgumentException if field or name are null or if name is
     * empty.
     */
    public static <E extends ValueChangeEvent<V>, V> void bindValueToCookie(HasValue<E, V> field, String name, Callback cb) {
        if (Objects.isNull(name) || name.isEmpty()) {
            throw new IllegalArgumentException("Name must not be null or empty");
        }
        if (Objects.isNull(field)) {
            throw new IllegalArgumentException("Field must not be null");
        }

        detectCookieValue(name, (v) -> {
            if (v != null) {
                cb.onValueDetected(v);
            }
        });

        field.addValueChangeListener((event) -> {
            setCookie(name, event.getValue().toString(), LocalDateTime.now().plusMonths(1l));
        });
    }

    /**
     * Binds a HasValue&lt;String&gt; to a cookie that lives for a month. The
     * cookies value is updated via a ValueChangeListener. Its crrent value is
     * copied into the HasValue&lt;String&gt;.
     *
     * @param field The HasValue&lt;String&gt; that gets bound.
     * @param name The name of the cookie
     *
     * @throws IllegalArgumentException if field or name are null or if name is
     * empty.
     */
    public static void bindValueToCookie(HasValue<? extends ValueChangeEvent<String>, String> field, String name) {
        if (Objects.isNull(name) || name.isEmpty()) {
            throw new IllegalArgumentException("Name must not be null or empty");
        }
        if (Objects.isNull(field)) {
            throw new IllegalArgumentException("Field must not be null");
        }

        detectCookieValue(name, (v) -> {
            if (v != null) {
                field.setValue(v);
            }
        });

        field.addValueChangeListener((event) -> {
            setCookie(name, event.getValue(), LocalDateTime.now().plusMonths(1l));
        });
    }
}
