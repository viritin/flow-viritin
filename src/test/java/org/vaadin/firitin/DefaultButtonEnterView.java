package org.vaadin.firitin;

import com.vaadin.flow.router.Route;
import org.vaadin.firitin.components.button.DefaultButton;

/** Where ENTER goes with {@link DefaultButton}, which finds out the form it belongs to. */
@Route
public class DefaultButtonEnterView extends EnterKeyDemo {

    public DefaultButtonEnterView() {
        super("ENTER and DefaultButton", """
                ENTER clicks the default button of the form the focus is in, and
                is left alone on what uses the key itself. Every step below should
                go as its "Expect" says.
                """, DefaultButtonLegacyEnterView.class, "the legacy way of listening");
    }

    @Override
    protected void configure(DefaultButton button) {
        // As it is by default
    }
}
