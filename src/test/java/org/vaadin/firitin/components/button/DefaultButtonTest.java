package org.vaadin.firitin.components.button;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import com.vaadin.browserless.BrowserlessUIContext;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Which default button ENTER clicks, by where the focus is. What a keyboard
 * does in a browser is tried in DefaultButtonEnterView; here are the rules.
 */
class DefaultButtonTest {

    private final VerticalLayout view = new VerticalLayout();

    private BrowserlessUIContext context;

    @BeforeEach
    void setUp() {
        context = BrowserlessUIContext.forComponent(view);
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    /** A field, a default button and another button, as forms tend to be. */
    static class Form extends HorizontalLayout {
        final TextField field = new TextField();
        final DefaultButton save = new DefaultButton("Save");
        final Button cancel = new Button("Cancel");

        Form() {
            add(field, cancel, save);
        }
    }

    @Test
    void twoFormsOnAPageEachHaveTheirOwnEnter() {
        Form first = new Form();
        Form second = new Form();
        view.add(first, second);

        assertEquals(first.save, clickedFrom(first.field));
        assertEquals(second.save, clickedFrom(second.field));
        assertEquals(Optional.of(first), first.save.getEnterScope());
    }

    @Test
    void enterElsewhereOnThePageIsNotForTheForm() {
        Form form = new Form();
        TextField filter = new TextField();
        Grid<String> grid = new Grid<>();
        view.add(filter, grid, form);

        assertEquals(null, clickedFrom(filter));
        assertEquals(null, clickedFrom(grid));
    }

    @Test
    void onAPageWithoutFieldsTheButtonIsForTheWholePage() {
        DefaultButton signIn = new DefaultButton("Sign in");
        Div text = new Div();
        view.add(text, new Div(signIn));

        assertEquals(signIn, clickedFrom(UI.getCurrent()));
        assertEquals(signIn, clickedFrom(text));
        assertEquals(Optional.of(UI.getCurrent()), signIn.getEnterScope());
    }

    @Test
    void withNothingFocusedTheOnlyButtonOfThePageIsClicked() {
        Form form = new Form();
        view.add(form);

        assertEquals(form.save, clickedFrom(UI.getCurrent()));
    }

    @Test
    void withNothingFocusedTheOutermostButtonIsClicked() {
        DefaultButton signIn = new DefaultButton("Sign in");
        Form signUp = new Form();
        view.add(new Div(signIn), new Div(new Div(signUp)));

        assertEquals(signIn, clickedFrom(UI.getCurrent()));
        assertEquals(signUp.save, clickedFrom(signUp.field), "but in the form, the form's own");
    }

    @Test
    void twoWithAnEqualClaimAreBothLeftAlone() {
        Form first = new Form();
        Form second = new Form();
        view.add(first, second);
        assertEquals(null, clickedFrom(UI.getCurrent()), "sibling forms, nothing focused");

        DefaultButton other = new DefaultButton("Save and close");
        first.add(other);
        assertEquals(null, clickedFrom(first.field), "two default buttons in one form");
    }

    @Test
    void aDialogKeepsEnterToItself() {
        Form page = new Form();
        view.add(page);
        Dialog dialog = new Dialog();
        Form inDialog = new Form();
        dialog.add(inDialog);
        DefaultButton ok = new DefaultButton("OK");
        Dialog confirmation = new Dialog();
        confirmation.getFooter().add(ok);

        dialog.open();
        context.roundTrip();
        assertEquals(inDialog.save, clickedFrom(inDialog.field));
        assertEquals(inDialog.save, clickedFrom(dialog), "just opened, the focus on the dialog itself");
        assertEquals(null, clickedFrom(page.field), "the page is behind the dialog");
        assertEquals(null, clickedFrom(UI.getCurrent()), "also when the focus is lost");

        confirmation.open();
        context.roundTrip();
        assertEquals(Optional.of(confirmation), ok.getEnterScope(), "a dialog without fields is the scope");
        assertEquals(ok, clickedFrom(confirmation));

        confirmation.close();
        dialog.close();
        context.roundTrip();
        assertEquals(page.save, clickedFrom(page.field));
    }

    @Test
    void theScopeCanBeSet() {
        Form form = new Form();
        TextField elsewhere = new TextField();
        VerticalLayout section = new VerticalLayout(elsewhere, form);
        view.add(section);
        assertEquals(null, clickedFrom(elsewhere));

        form.save.setEnterScope(section);
        assertEquals(form.save, clickedFrom(elsewhere));
        assertEquals(Optional.of(section), form.save.getEnterScope());

        form.save.setEnterScope(null);
        assertEquals(null, clickedFrom(elsewhere));
    }

    @Test
    void aButtonThatCannotBeClickedIsNotClicked() {
        Form form = new Form();
        view.add(form);

        form.save.setEnabled(false);
        assertEquals(null, clickedFrom(form.field));
        form.save.setEnabled(true);

        form.setVisible(false);
        assertEquals(null, clickedFrom(UI.getCurrent()));
        form.setVisible(true);

        form.save.setEnterShortcutEnabled(false);
        assertFalse(form.save.isEnterShortcutEnabled());
        assertEquals(null, clickedFrom(form.field));
        form.save.setEnterShortcutEnabled(true);
        assertTrue(form.save.isEnterShortcutEnabled());

        view.remove(form);
        assertEquals(null, clickedFrom(UI.getCurrent()));
        view.add(form);
        assertEquals(form.save, clickedFrom(form.field), "and back again, once");
    }

    @Test
    void aButtonListeningTheLegacyWayIsLeftToItsShortcut() {
        Form form = new Form();
        view.add(form);
        form.save.setLegacyEnterShortcut(true);
        assertEquals(null, clickedFrom(form.field));
        form.save.setLegacyEnterShortcut(false);
        assertEquals(form.save, clickedFrom(form.field));
    }

    /** The button ENTER clicks with the focus on the component, or null. */
    private static DefaultButton clickedFrom(Component focused) {
        return EnterKeyRouter.of(UI.getCurrent()).buttonFor(focused.getElement()).orElse(null);
    }
}
