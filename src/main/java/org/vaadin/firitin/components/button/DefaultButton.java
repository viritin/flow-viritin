package org.vaadin.firitin.components.button;

import com.vaadin.flow.component.*;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;

import java.util.Optional;

/**
 * A Button to use for primary actions, like saving. Styled accordingly, and
 * clicked by ENTER where the key belongs to it.
 * <p>
 * The key works where it would in a native form: in the fields that belong
 * with the button, but not on another button, a link or in a text area, which
 * use the key themselves. What belongs with the button is found out by itself:
 * the smallest part of the page that holds the button together with a field, a
 * dialog or a popover at most. So two forms on one page each get their own
 * ENTER, and a button on a page without fields is clicked wherever the key is
 * pressed. Where that is not right, {@link #setEnterScope(Component)} says it.
 * <p>
 * Before version 3.11 the button listened to ENTER on the whole page, whatever
 * had the focus. {@link #setLegacyEnterShortcut(boolean)} brings that back.
 *
 * @author mstahv
 */
public class DefaultButton extends VButton {

    /**
     * Creates an empty button.
     */
    public DefaultButton() {
        configureDefaultStyling();
    }

    /**
     * Creates a button with given icon and listener.
     *
     * @param icon the icon
     * @param clickListener the listener to handle click
     */
    public DefaultButton(Component icon, ComponentEventListener<ClickEvent<Button>> clickListener) {
        super(icon, clickListener);
        configureDefaultStyling();
    }


    /**
     * Creates a button with given icon and listener. The listener is of
     * type BasicClickListener, which doesn't receive the click event,
     * making it easier to use with method references.
     *
     * @param icon the icon
     * @param clickListener the listener to handle click
     */
    public DefaultButton(Component icon, BasicClickListener clickListener) {
        super(icon, clickListener);
        configureDefaultStyling();
    }

    /**
     * Creates a button with given icon.
     *
     * @param icon the icon
     */
    public DefaultButton(Component icon) {
        super(icon);
        configureDefaultStyling();
    }

    /**
     * Creates a button with given text, icon and listener.
     *
     * @param text the text
     * @param icon the icon
     * @param clickListener the listener to handle click
     */
    public DefaultButton(String text, Component icon, ComponentEventListener<ClickEvent<Button>> clickListener) {
        super(text, icon, clickListener);
        configureDefaultStyling();
    }

    /**
     * Creates a button with given text, icon and listener.
     *
     * @param text the text
     * @param icon the icon
     * @param clickListener the listener to handle click
     */
    public DefaultButton(Component icon, String text, ComponentEventListener<ClickEvent<Button>> clickListener) {
        super(icon, text, clickListener);
        configureDefaultStyling();
    }

    /**
     * Creates a button with given text, icon and listener. The listener is of
     * type BasicClickListener, which doesn't receive the click event,
     * making it easier to use with method references.
     *
     * @param text the text
     * @param icon the icon
     * @param clickListener the listener to handle click
     */
    public DefaultButton(String text, Component icon, BasicClickListener clickListener) {
        super(text, icon, clickListener);
        configureDefaultStyling();
    }

    /**
     * Creates a button with given text and icon.
     *
     * @param text the text
     * @param icon the icon
     */
    public DefaultButton(String text, Component icon) {
        super(text, icon);
        configureDefaultStyling();
    }

    /**
     * Creates a button with given icon and text.
     * @param icon the icon
     * @param text the text
     */
    public DefaultButton(Component icon, String text) {
        super(icon, text);
        configureDefaultStyling();
    }

    /**
     * Creates a button with given text and listener.
     * @param text the text
     * @param clickListener the listener to handle click
     */
    public DefaultButton(String text, ComponentEventListener<ClickEvent<Button>> clickListener) {
        super(text, clickListener);
        configureDefaultStyling();
    }

    /**
     * Creates a button with given text and listener. The listener is of
     * type BasicClickListener, which doesn't receive the click event,
     * making it easier to use with method references.
     *
     * @param text the text
     * @param clickListener the listener to handle click
     */
    public DefaultButton(String text, BasicClickListener clickListener) {
        super(text, clickListener);
        configureDefaultStyling();
    }

    /**
     * Creates a button with given text.
     * @param text the text
     */
    public DefaultButton(String text) {
        super(text);
        configureDefaultStyling();
    }

    /**
     * configures the default styling for the default button
     */
    protected void configureDefaultStyling() {
        withThemeVariants(ButtonVariant.LUMO_PRIMARY);
    }

    /**
     * Tells whether this button is clicked by the ENTER key.
     *
     * @return true when the button listens to ENTER
     */
    public boolean isEnterShortcutEnabled() {
        return enterShortcutEnabled;
    }

    /**
     * Controls whether this button is clicked by the ENTER key. On by default,
     * which is the point of the class.
     *
     * @param enterShortcutEnabled true to click this button on ENTER
     */
    public void setEnterShortcutEnabled(boolean enterShortcutEnabled) {
        this.enterShortcutEnabled = enterShortcutEnabled;
        applyEnterHandling();
    }

    /**
     * Sets the part of the page in which ENTER clicks this button, in place
     * of the one found by itself: the smallest that holds the button together
     * with a field. The UI as the scope makes it the button of the whole page.
     *
     * @param scope the component to press ENTER in, or null for the default
     * @since 3.11
     */
    public void setEnterScope(Component scope) {
        this.enterScope = scope;
    }

    /**
     * Sets the part of the page in which ENTER clicks this button.
     *
     * @param scope the component to press ENTER in, or null for the default
     * @return this button
     * @see #setEnterScope(Component)
     * @since 3.11
     */
    public DefaultButton withEnterScope(Component scope) {
        setEnterScope(scope);
        return this;
    }

    /**
     * Gets the part of the page in which ENTER clicks this button right now:
     * the one set, or else the one found by itself.
     *
     * @return the scope, or empty while the button is not attached or it
     *         listens the legacy way
     * @since 3.11
     */
    public Optional<Component> getEnterScope() {
        if (isLegacyEnterShortcut()) {
            return Optional.empty();
        }
        return getUI().map(ui -> EnterKeyRouter.of(ui).scopeOf(this))
                .flatMap(com.vaadin.flow.dom.Element::getComponent);
    }

    Component getExplicitEnterScope() {
        return enterScope;
    }

    /**
     * Tells whether this button listens to ENTER the way it did before version
     * 3.11.
     *
     *
     * @return true when ENTER anywhere on the page clicks this button
     * @see #setLegacyEnterShortcut(boolean)
     * @since 3.11
     */
    public boolean isLegacyEnterShortcut() {
        return legacyEnterShortcut != null ? legacyEnterShortcut : legacyEnterShortcutDefault;
    }

    /**
     * Makes this button listen to ENTER the way it did before version 3.11:
     * with a shortcut on the whole page, whatever has the focus. Then also
     * another DefaultButton on the page is clicked by the same key, and so is
     * this one when the key is pressed on another button or in a text area.
     * For an application that counts on the old behaviour until it is changed.
     *
     * @param legacy true to listen on the whole page
     * @see #setLegacyEnterShortcutDefault(boolean)
     * @since 3.11
     */
    public void setLegacyEnterShortcut(boolean legacy) {
        this.legacyEnterShortcut = legacy;
        applyEnterHandling();
    }

    /**
     * Sets how the buttons listen to ENTER that have not been told otherwise
     * with {@link #setLegacyEnterShortcut(boolean)}, for the whole application.
     * Call it at startup: it applies to the buttons attached after it.
     *
     * @param legacy true to listen on the whole page, as before version 3.11
     * @since 3.11
     */
    public static void setLegacyEnterShortcutDefault(boolean legacy) {
        legacyEnterShortcutDefault = legacy;
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        applyEnterHandling();
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        // The one joined on attach: when a session ends, the UI is not there to ask any more
        if (router != null) {
            router.remove(this);
            router = null;
        }
        super.onDetach(detachEvent);
    }

    /** Listens to ENTER the way the settings say now, if attached. */
    private void applyEnterHandling() {
        UI ui = getUI().orElse(null);
        if (ui == null) {
            return;
        }
        boolean legacy = isLegacyEnterShortcut();
        router = EnterKeyRouter.of(ui);
        if (legacy) {
            router.remove(this);
        } else {
            router.add(this);
        }
        if (legacy && enterShortcutEnabled) {
            /*
               At most one registration: each call of addClickShortcut registers
               a new one, and the registration survives a detach on its own.
            */
            if (enterShortcut == null) {
                enterShortcut = addClickShortcut(Key.ENTER);
            }
        } else if (enterShortcut != null) {
            enterShortcut.remove();
            enterShortcut = null;
        }
    }

    private static volatile boolean legacyEnterShortcutDefault = false;

    private Boolean legacyEnterShortcut;
    private EnterKeyRouter router;
    private ShortcutRegistration enterShortcut;
    private boolean enterShortcutEnabled = true;
    private Component enterScope;

}
