package org.vaadin.firitin.components.button;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.vaadin.firitin.DefaultButtonEnterView;
import org.vaadin.firitin.VaadinPage;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/**
 * What a keyboard does with {@link DefaultButton}, in a real browser: the steps
 * of {@link DefaultButtonEnterView}. The rules themselves are in
 * {@link DefaultButtonTest}. Run with {@code -Dviritin.it.browser=firefox} or
 * {@code webkit} for the other browsers.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class DefaultButtonEnterIT {

    @RegisterExtension
    final VaadinPage vaadin = new VaadinPage(DefaultButtonEnterView.class);

    private Page page() {
        return vaadin.page();
    }

    @Test
    public void enterInAFormSavesThatFormOnly() {
        input("first-name").fill("Ada");
        page().keyboard().press("Enter");
        input("second-name").fill("Bob");
        page().keyboard().press("Enter");
        assertLog("saved first: Ada", "saved second: Bob");
    }

    @Test
    public void enterOnAnotherButtonIsForThatButton() {
        input("first-name").fill("Ada");
        button("Cancel first").focus();
        page().keyboard().press("Enter");
        assertLog("cancelled first");
    }

    @Test
    public void enterOnTheDefaultButtonClicksItOnce() {
        button("Save first").focus();
        page().keyboard().press("Enter");
        assertLog("saved first: ");
    }

    @Test
    public void tabbingToTheButtonsWorksAsOnAnyPage() {
        checkbox("first-urgent").focus();
        page().keyboard().press("Tab");
        assertThat(button("Save first")).isFocused();
        page().keyboard().press("Tab");
        assertThat(button("Cancel first")).isFocused();
        page().keyboard().press("Enter");
        assertLog("cancelled first");
    }

    @Test
    public void enterInATextAreaIsANewLine() {
        Locator notes = page().locator("#first-notes textarea");
        notes.focus();
        page().keyboard().type("one");
        page().keyboard().press("Enter");
        page().keyboard().type("two");
        assertThat(notes).hasValue("one\ntwo");
        assertLog();
    }

    @Test
    public void enterPicksFromAnOpenComboBoxAndSavesFromAClosedOne() {
        Locator choice = input("first-choice");
        choice.click();
        assertThat(page().locator("vaadin-combo-box-item").first()).isVisible();
        page().keyboard().press("ArrowDown");
        page().keyboard().press("ArrowDown");
        overlaySettles();
        page().keyboard().press("Enter");
        assertThat(choice).hasValue("Banana");
        assertLog();

        choice.focus();
        page().keyboard().press("Enter");
        assertLog("mark", "saved first: ");
    }

    @Test
    public void enterOpensASelectAndPicksFromIt() {
        Locator kind = page().locator("#first-kind");
        kind.locator("vaadin-select-value-button").focus();
        page().keyboard().press("Enter");
        assertThat(page().locator("vaadin-select-item").first()).isVisible();
        overlaySettles();
        page().keyboard().press("Enter");
        // The key of the first item, Small
        assertThat(kind).hasJSProperty("value", "1");
        assertLog();
    }

    @Test
    public void enterAfterTypingADateSavesWithThatDate() {
        Locator due = input("first-due");
        due.focus();
        page().keyboard().type("2/1/2026");
        // Typing opens the calendar, as a person would see
        assertThat(page().locator("vaadin-date-picker-overlay-content")).isVisible();
        page().keyboard().press("Enter");
        assertLog("saved first: , due 2026-01-02");
    }

    @Test
    public void enterPicksADateFromTheCalendar() {
        Locator due = input("first-due");
        due.focus();
        page().keyboard().press("ArrowDown");
        assertThat(page().locator("vaadin-date-picker-overlay-content")).isVisible();
        overlaySettles();
        page().keyboard().press("ArrowRight");
        overlaySettles();
        page().keyboard().press("Enter");
        assertThat(due).not().hasValue("");
        assertLog();
    }

    @Test
    public void enterOnACheckboxSavesLikeInANativeForm() {
        checkbox("first-urgent").focus();
        page().keyboard().press("Enter");
        assertLog("saved first: ");
    }

    @Test
    public void enterWithAModifierIsNotForTheButton() {
        input("first-name").focus();
        page().keyboard().press("Shift+Enter");
        page().keyboard().press("Control+Enter");
        page().keyboard().press("Alt+Enter");
        assertLog();
    }

    @Test
    public void enterOutsideTheFormsSavesNothing() {
        input("filter").fill("x");
        page().keyboard().press("Enter");
        page().getByRole(AriaRole.GRIDCELL, new Page.GetByRoleOptions().setName("One")).click();
        page().keyboard().press("Enter");
        page().getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Try these")).click();
        page().keyboard().press("Enter");
        assertLog();
    }

    @Test
    public void enterInAJustOpenedDialogIsForTheDialog() {
        button("Open a dialog with a form").click();
        assertThat(input("dialog-name")).isVisible();
        // Until the dialog takes the focus, the key would be for the button that opened it
        assertThat(button("Open a dialog with a form")).not().isFocused();
        page().keyboard().press("Enter");
        assertThat(input("dialog-name")).hasCount(0);
        assertLog("saved dialog: ");
    }

    @Test
    public void enterInADialogsFieldSavesTheDialogOnly() {
        input("first-name").fill("Ada");
        button("Open a dialog with a form").click();
        input("dialog-name").fill("Cy");
        page().keyboard().press("Enter");
        assertThat(input("dialog-name")).hasCount(0);
        assertLog("saved dialog: Cy");

        // And the page is the page again
        input("second-name").fill("Bob");
        page().keyboard().press("Enter");
        assertLog("saved dialog: Cy", "mark", "saved second: Bob");
    }

    @Test
    public void enterOnADialogsCancelOnlyCancels() {
        button("Open a dialog with a form").click();
        button("Cancel dialog").focus();
        page().keyboard().press("Enter");
        assertThat(input("dialog-name")).hasCount(0);
        assertLog("cancelled dialog");
    }

    @Test
    public void enterInADialogWithoutFieldsConfirms() {
        button("Open a confirmation").click();
        assertThat(button("OK")).isVisible();
        assertThat(button("Open a confirmation")).not().isFocused();
        page().keyboard().press("Enter");
        assertThat(button("OK")).hasCount(0);
        assertLog("confirmed");
    }

    @Test
    public void enterInAPopoverSavesThePopoverOnly() {
        button("Open a popover with a form").click();
        input("popover-name").fill("Di");
        page().keyboard().press("Enter");
        assertLog("saved popover: Di");
    }

    @Test
    public void aFormAddedAgainSavesOnce() {
        button("Remove the first form and add it again").click();
        // Moving the form takes the focus from its fields, so not before it is done
        assertThat(page().locator("#log")).containsText("first form added again");
        input("first-name").fill("Ada");
        page().keyboard().press("Enter");
        assertLog("first form added again", "saved first: Ada");
    }

    /** An overlay moves the focus to what it highlights a moment after opening. */
    private void overlaySettles() {
        page().waitForTimeout(300);
    }

    private Locator input(String fieldId) {
        return page().locator("#" + fieldId + " input");
    }

    private Locator checkbox(String id) {
        return page().locator("#" + id + " input[type=checkbox]");
    }

    private Locator button(String text) {
        return page().getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(text).setExact(true));
    }

    /**
     * Asserts that the clicks so far are exactly the given ones. It marks the log
     * first and waits for the mark, so that a click still on its way is seen too.
     */
    private void assertLog(String... lines) {
        // Not a click of the mouse: an overlay left open would be in its way, and it would move the focus
        page().locator("#mark").dispatchEvent("click");
        String expected = String.join("\n", lines);
        assertThat(page().locator("#log")).hasText(
                (expected.isEmpty() ? "" : expected + "\n") + "mark\n",
                new com.microsoft.playwright.assertions.LocatorAssertions.HasTextOptions().setUseInnerText(true));
    }
}
