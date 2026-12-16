package org.vaadin.firitin.appframework;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.BeforeLeaveEvent.ContinueNavigationAction;
import com.vaadin.flow.router.BeforeLeaveObserver;

/**
 * A view that blocks leaving while it has unsaved changes, to try out how the
 * layout's navigation feedback (latency compensation) behaves when a
 * navigation from the menu is postponed: the clicked menu item should give
 * the highlight back and the view should come back from the fade once the
 * confirmation dialog is shown, and "Discard" should then complete the
 * navigation normally.
 * <p>
 * The feedback is easiest to see with a slow connection: use the "slow server"
 * option below, or throttle the network in the browser's developer tools.
 */
@MenuItem(title = "Unsaved changes", order = MenuItem.BEGINNING)
public class UnsavedChangesView extends MyAbstractView implements BeforeLeaveObserver {

    private final NotesArea notes = new NotesArea();
    private final Checkbox slowServer = new Checkbox("Slow server: wait 1.5 s before answering a navigation away");
    private final Checkbox navigationFeedback = new Checkbox("Navigation feedback (latency compensation)", true,
            e -> findAncestor(MainLayout.class).setNavigationFeedback(e.getValue()));
    private String savedValue = "";

    public UnsavedChangesView() {
        add(new Paragraph("Type something and then pick another view from the menu. "
                + "Leaving is blocked until you save or discard the changes."));
        add(notes, new Actions(), slowServer, navigationFeedback);
    }

    @Override
    public void beforeLeave(BeforeLeaveEvent event) {
        if (slowServer.getValue()) {
            try {
                Thread.sleep(1500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (hasChanges()) {
            new DiscardChangesDialog(event.postpone()).open();
        }
    }

    private boolean hasChanges() {
        return !notes.getValue().equals(savedValue);
    }

    private class NotesArea extends TextArea {
        NotesArea() {
            super("Notes");
            setWidthFull();
            setValueChangeMode(ValueChangeMode.EAGER);
            addValueChangeListener(e -> setHelperText(hasChanges() ? "Unsaved changes" : null));
        }
    }

    private class Actions extends HorizontalLayout {
        Actions() {
            Button save = new Button("Save", e -> {
                savedValue = notes.getValue();
                notes.setHelperText(null);
            });
            save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            add(save, new Button("Revert", e -> notes.setValue(savedValue)));
        }
    }

    private static class DiscardChangesDialog extends ConfirmDialog {
        DiscardChangesDialog(ContinueNavigationAction action) {
            setHeader("Discard unsaved changes?");
            setText("Your notes have not been saved.");
            setCancelable(true);
            setCancelText("Keep editing");
            setConfirmText("Discard");
            setConfirmButtonTheme("error primary");
            addConfirmListener(e -> action.proceed());
        }
    }
}
