package org.vaadin.firitin;

import com.vaadin.flow.router.Route;
import org.vaadin.firitin.components.button.DefaultButton;

/**
 * Where ENTER goes with a {@link DefaultButton} that listens to the key on the
 * whole page, as earlier versions did.
 */
@Route
public class DefaultButtonLegacyEnterView extends EnterKeyDemo {

    public DefaultButtonLegacyEnterView() {
        super("ENTER and DefaultButton, the legacy way", """
                With `setLegacyEnterShortcut(true)` ENTER clicks every default
                button of the page, whatever has the focus, as in earlier
                versions. This page is for comparing: "Expect" below says what
                the button does by default, and here many of the steps go
                otherwise. As tried in Chrome with Vaadin 25.4:

                - Steps 1, 2, 7, 12, 13 and 14 save **both** forms.
                - Step 3 cancels and saves both forms. Step 4 saves the first form twice and the second once.
                - Step 5 makes the new line and saves both forms.
                - Steps 15 and 17 save the two forms behind the dialog, and the dialog stays open.
                - Step 16 cancels the dialog and saves it.
                - Steps 6 and 11 go as expected. So does ENTER in the field of the dialog.
                """, DefaultButtonEnterView.class, "the default way of listening");
    }

    @Override
    protected void configure(DefaultButton button) {
        button.setLegacyEnterShortcut(true);
    }
}
