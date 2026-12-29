package org.vaadin.firitin.components.button;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.ModalityMode;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.popover.Popover;
import com.vaadin.flow.dom.DomEvent;
import com.vaadin.flow.dom.DomListenerRegistration;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.internal.StateNode;
import com.vaadin.flow.internal.nodefeature.ElementData;

import java.io.Serializable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Decides which {@link DefaultButton} a press of ENTER clicks, one router for
 * each UI. It listens to the key in one place, the page, and picks the button
 * by where the focus is, like a browser does for a native form:
 * <ol>
 * <li>A key pressed on something that uses ENTER itself is left alone: another
 * button, a link, a text area, an open drop-down, a grid cell.</li>
 * <li>Otherwise the button whose scope the focus is in is clicked; of nested
 * scopes the innermost.</li>
 * <li>With the focus on no field, but on the page or a container such as a
 * dialog that just opened, the outermost button in there is clicked.</li>
 * <li>When two buttons have an equal claim, neither is clicked.</li>
 * </ol>
 * The scope of a button is the one given to it, or else the smallest part of
 * the page that holds the button together with a field; a dialog or a popover
 * at most. A button on a page without fields has the page as its scope.
 */
final class EnterKeyRouter implements Serializable {

    /**
     * The focused element, also when it is inside a shadow root. Not
     * mapEventTargetElement(): for a listener on the UI that gave the page
     * itself for the fields of a view, when tried with Vaadin 25.4.
     */
    private static final String FOCUSED = "event.composedPath()[0]";

    /** What keeps the key to itself. */
    private static final String USES_ENTER_ITSELF = "button, a[href], textarea, select, summary, "
            + "[contenteditable=''], [contenteditable='true'], [role='button'], [role='link'], "
            + "[role='menuitem'], [role='menuitemcheckbox'], [role='menuitemradio'], [role='option'], "
            + "[role='tab'], [role='treeitem'], [role='gridcell'], [role='columnheader'], [role='row'], "
            + "[aria-expanded='true']";

    /* A string filter is not for a strict Content Security Policy; see csp.md. */
    private static final String FILTER = "event.key === 'Enter' && !event.repeat && !event.isComposing"
            + " && !event.defaultPrevented"
            + " && !(event.shiftKey || event.ctrlKey || event.altKey || event.metaKey)"
            + " && !(" + FOCUSED + ".matches && " + FOCUSED + ".matches(\""
            + USES_ENTER_ITSELF + "\"))";

    private final UI ui;
    private final Set<DefaultButton> buttons = new LinkedHashSet<>();

    private DomListenerRegistration listener;

    private EnterKeyRouter(UI ui) {
        this.ui = ui;
    }

    static EnterKeyRouter of(UI ui) {
        EnterKeyRouter router = ComponentUtil.getData(ui, EnterKeyRouter.class);
        if (router == null) {
            router = new EnterKeyRouter(ui);
            ComponentUtil.setData(ui, EnterKeyRouter.class, router);
        }
        return router;
    }

    void add(DefaultButton button) {
        buttons.add(button);
        if (listener == null) {
            // Heard also from a dialog whose modality makes the page inert for the server
            listener = ui.getElement().addEventListener("keydown", this::enterPressed)
                    .setFilter(FILTER).addEventDataElement(FOCUSED).allowInert();
        }
    }

    /** Without buttons the key is not listened to, so that it does not make requests for nothing. */
    void remove(DefaultButton button) {
        buttons.remove(button);
        if (buttons.isEmpty() && listener != null) {
            listener.remove();
            listener = null;
        }
    }

    private void enterPressed(DomEvent event) {
        Element focused = event.getEventDataElement(FOCUSED).orElse(ui.getElement());
        buttonFor(focused).ifPresent(button -> ComponentUtil.fireEvent(button, new ClickEvent<>(button)));
    }

    /** The button that ENTER clicks when pressed with the focus on the given element. */
    Optional<DefaultButton> buttonFor(Element focused) {
        // A dialog or a popover keeps the key to itself, and a modal one also from the page behind it
        Element boundary = boundaryOf(focused);
        if (boundary == null && hasOpenModalDialog()) {
            return Optional.empty();
        }
        // Buttons share their ancestors: each part of the page is searched for fields once for a key
        Map<StateNode, Boolean> hasField = new HashMap<>();
        List<Candidate> candidates = new ArrayList<>();
        for (DefaultButton button : buttons) {
            if (button.isEnterShortcutEnabled() && button.isEnabled() && isShown(button)
                    && Objects.equals(boundary, boundaryOf(button.getElement()))) {
                Element scope = scopeOf(button, hasField);
                candidates.add(new Candidate(button, scope, depth(scope)));
            }
        }
        // The focus within a scope: the innermost one
        List<Candidate> around = candidates.stream().filter(c -> isInside(focused, c.scope())).toList();
        if (!around.isEmpty()) {
            return only(around, Comparator.comparingInt(Candidate::depth).reversed());
        }
        // The focus on what holds the button, like the page itself: the outermost one
        List<Candidate> within = candidates.stream()
                .filter(c -> isInside(c.button().getElement(), focused)).toList();
        return only(within, Comparator.comparingInt(Candidate::depth));
    }

    /** The first by the order, unless another one is as good. */
    private static Optional<DefaultButton> only(List<Candidate> candidates, Comparator<Candidate> order) {
        List<Candidate> sorted = candidates.stream().sorted(order).toList();
        if (sorted.isEmpty() || sorted.size() > 1 && order.compare(sorted.get(0), sorted.get(1)) == 0) {
            return Optional.empty();
        }
        return Optional.of(sorted.getFirst().button());
    }

    /** The part of the page in which ENTER is for this button. */
    Element scopeOf(DefaultButton button) {
        return scopeOf(button, new HashMap<>());
    }

    private Element scopeOf(DefaultButton button, Map<StateNode, Boolean> hasField) {
        if (button.getExplicitEnterScope() != null) {
            return button.getExplicitEnterScope().getElement();
        }
        for (Element ancestor = button.getElement().getParent(); ancestor != null; ancestor = ancestor.getParent()) {
            if (ancestor.equals(ui.getElement()) || isBoundary(ancestor)
                    || hasField.computeIfAbsent(ancestor.getNode(), EnterKeyRouter::hasField)) {
                return ancestor;
            }
        }
        return ui.getElement();
    }

    /** The dialog or popover the element is in, or null. */
    private static Element boundaryOf(Element element) {
        for (Element e = element; e != null; e = e.getParent()) {
            if (isBoundary(e)) {
                return e;
            }
        }
        return null;
    }

    private boolean hasOpenModalDialog() {
        return anyElement(ui.getElement().getNode(), element -> element.getComponent()
                .filter(c -> c instanceof Dialog dialog && dialog.isOpened()
                        && dialog.getModality() != ModalityMode.MODELESS)
                .isPresent());
    }

    /** What a scope never reaches out of. */
    private static boolean isBoundary(Element element) {
        return element.getComponent().filter(c -> c instanceof Dialog || c instanceof Popover).isPresent();
    }

    private static boolean hasField(StateNode node) {
        return anyElement(node, EnterKeyRouter::isField);
    }

    /** Searches the node and what is under it, virtual children too, until one matches. */
    private static boolean anyElement(StateNode root, Predicate<Element> test) {
        Deque<StateNode> stack = new ArrayDeque<>();
        stack.push(root);
        while (!stack.isEmpty()) {
            StateNode node = stack.pop();
            if (node.hasFeature(ElementData.class) && test.test(Element.get(node))) {
                return true;
            }
            node.forEachChild(stack::push);
        }
        return false;
    }

    /** Also a field made as a Composite, which shares its element with what it wraps. */
    private static boolean isField(Element element) {
        Component component = element.getComponent().orElse(null);
        while (component != null && component.getElement().equals(element)) {
            if (component instanceof HasValue && component.isVisible()) {
                return true;
            }
            component = component.getParent().orElse(null);
        }
        return false;
    }

    private static boolean isShown(Component component) {
        for (Component c = component; c != null; c = c.getParent().orElse(null)) {
            if (!c.isVisible()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isInside(Element element, Element container) {
        for (Element e = element; e != null; e = e.getParent()) {
            if (e.equals(container)) {
                return true;
            }
        }
        return false;
    }

    private static int depth(Element element) {
        int depth = 0;
        for (Element e = element.getParent(); e != null; e = e.getParent()) {
            depth++;
        }
        return depth;
    }

    private record Candidate(DefaultButton button, Element scope, int depth) implements Serializable {
    }
}
