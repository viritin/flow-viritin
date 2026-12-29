package org.vaadin.firitin;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.popover.Popover;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.RouterLink;
import org.vaadin.firitin.components.RichText;
import org.vaadin.firitin.components.button.DefaultButton;

/**
 * Several default buttons on one page, to try where ENTER goes, with the steps
 * to try at the top. Each click shows a notification and is written to the log.
 * The same page for both ways the button can listen to the key, so that they
 * can be compared: see {@link DefaultButtonEnterView} and
 * {@link DefaultButtonLegacyEnterView}.
 */
abstract class EnterKeyDemo extends VerticalLayout {

    private final Pre log = new Pre();
    private final Form first = new Form("first");

    /** Sets the button up for the way of listening this page is about. */
    protected abstract void configure(DefaultButton button);

    private DefaultButton defaultButton(String text, Runnable action) {
        DefaultButton button = new DefaultButton(text, action::run);
        configure(button);
        return button;
    }

    /**
     * @param title what is tried here
     * @param intro what to know before trying, in Markdown
     * @param other the same page with the other way of listening
     */
    protected EnterKeyDemo(String title, String intro, Class<? extends EnterKeyDemo> other, String otherTitle) {
        log.setId("log");
        add(new RichText().withMarkDown("# " + title + "\n\n" + intro));
        add(new Paragraph(new RouterLink("Compare with " + otherTitle, other)));
        add(new RichText().withMarkDown("""
                ## Try these

                Each click shows a notification and is written to the log at the bottom.

                | # | Do this | Expect |
                | --- | --- | --- |
                | 1 | Type a name in the first form, press ENTER | "saved first" with the name |
                | 2 | The same in the second form | "saved second" only |
                | 3 | Tab to **Cancel first**, press ENTER | "cancelled first", nothing saved |
                | 4 | Tab to **Save first**, press ENTER | saved once, not twice |
                | 5 | Press ENTER in **Notes** | a new line, nothing saved |
                | 6 | Open **Choice**, pick with the arrow keys and ENTER | the choice is made, nothing saved |
                | 7 | Press ENTER again in the closed **Choice** | "saved first" |
                | 8 | Open **Kind** with ENTER, pick with the arrow keys and ENTER | the kind is chosen, nothing saved |
                | 9 | Type a date in **Due** (day/month/year), press ENTER | "saved first" with that date, as in a native form |
                | 9b | Open the calendar of **Due** with the arrow down key, move with the arrows, press ENTER | the date is picked, nothing saved |
                | 10 | Tab to **Urgent**, press ENTER | "saved first", as in a native form |
                | 11 | Press Shift+ENTER in a name field | nothing |
                | 12 | Press ENTER in the filter under the forms | nothing: it belongs to no form |
                | 13 | Click a row of the grid, press ENTER | nothing |
                | 14 | Click this text, press ENTER | nothing: the two forms have an equal claim |
                | 15 | Open the dialog, press ENTER at once | "saved dialog" |
                | 16 | Open the dialog, tab to **Cancel dialog**, press ENTER | "cancelled dialog" only |
                | 17 | Open the confirmation, press ENTER at once | "confirmed" |
                | 18 | Open the popover, type in its field, press ENTER | "saved popover" only |
                | 19 | Click **Remove the first form and add it again**, then do step 1 | "first form added again", then saved once |
                """));
        add(first, new Form("second"));
        add(new TextField("A filter that belongs to no form") {{
            setId("filter");
        }});
        add(new Grid<String>() {{
            addColumn(s -> s).setHeader("Rows");
            setItems("One", "Two");
            setAllRowsVisible(true);
        }});
        add(new HorizontalLayout(
                new Button("Open a dialog with a form", e -> new FormDialog().open()),
                new Button("Open a confirmation", e -> new Confirmation().open()),
                new PopoverButton(),
                new Button("Remove the first form and add it again", e -> {
                    remove(first);
                    addComponentAtIndex(3, first);
                    log("first form added again");
                }),
                new Button("Mark the log", e -> log("mark")) {{
                    setId("mark");
                    setTooltipText("For the automated test: a line that tells what came before it");
                }}));
        add(new H3("Log"), log);
    }

    /** Says what was clicked, on the screen for a person and in the log for keeping count. */
    private void log(String line) {
        Notification.show(line, 2000, Notification.Position.TOP_END);
        log.setText(log.getText() + line + "\n");
    }

    class Form extends VerticalLayout {
        private final TextField name = new TextField("Name");
        private final Due due;

        Form(String id) {
            due = new Due(id);
            name.setId(id + "-name");
            setPadding(false);
            add(new H3("The " + id + " form"));
            add(new HorizontalLayout(name, new Choice(id), new Kind(id), due, new Notes(id)));
            add(new Urgent(id));
            add(new HorizontalLayout(
                    defaultButton("Save " + id, () -> log("saved " + id + ": " + name.getValue()
                            + (due.isEmpty() ? "" : ", due " + due.getValue()))),
                    new Button("Cancel " + id, e -> log("cancelled " + id))));
        }
    }

    static class Choice extends ComboBox<String> {
        Choice(String id) {
            super("Choice");
            setId(id + "-choice");
            setItems("Apple", "Banana", "Cherry");
        }
    }

    static class Kind extends Select<String> {
        Kind(String id) {
            setLabel("Kind");
            setId(id + "-kind");
            setItems("Small", "Medium", "Large");
        }
    }

    static class Due extends DatePicker {
        Due(String id) {
            super("Due");
            setId(id + "-due");
            setLocale(java.util.Locale.UK);
        }
    }

    static class Notes extends TextArea {
        Notes(String id) {
            super("Notes");
            setId(id + "-notes");
        }
    }

    static class Urgent extends Checkbox {
        Urgent(String id) {
            super("Urgent");
            setId(id + "-urgent");
        }
    }

    class FormDialog extends Dialog {
        FormDialog() {
            setHeaderTitle("A dialog");
            TextField name = new TextField("Name");
            name.setId("dialog-name");
            add(name);
            getFooter().add(new Button("Cancel dialog", e -> {
                log("cancelled dialog");
                close();
            }), defaultButton("Save dialog", () -> {
                log("saved dialog: " + name.getValue());
                close();
            }));
        }
    }

    /** A dialog without fields. */
    class Confirmation extends Dialog {
        Confirmation() {
            setHeaderTitle("Sure?");
            getFooter().add(new Button("Cancel", e -> close()), defaultButton("OK", () -> {
                log("confirmed");
                close();
            }));
        }
    }

    /** Opens a small form in a popover next to itself. */
    class PopoverButton extends Button {
        PopoverButton() {
            super("Open a popover with a form");
            TextField name = new TextField("Name");
            name.setId("popover-name");
            Popover popover = new Popover();
            popover.setTarget(this);
            popover.add(new VerticalLayout(name,
                    defaultButton("Save popover", () -> log("saved popover: " + name.getValue()))));
        }
    }
}
