package org.vaadin.firitin.layouts.gridsystems.patterns;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.signals.Signal;
import org.vaadin.firitin.components.cssgrid.Area;
import org.vaadin.firitin.components.cssgrid.CssGrid;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * A base for page layouts built of named regions, such as a header, a
 * sidebar and the main content. Each region holds at most one component,
 * placed by a named grid area. Subclasses only describe where the regions go,
 * in {@link #arrange(boolean)}. The layout takes the full width of its
 * parent by default.
 * <p>
 * The components are kept in the DOM in the order of the region enum,
 * whatever order they are set in. Keyboard navigation and screen readers
 * follow the DOM, not the visual placement, so declare the regions in a
 * sensible reading order.
 * </p>
 * <p>
 * Layouts can be stacked to a single column when the layout itself is
 * narrower than a given width, see {@link #setStackBelow(int)}. The width is
 * reported by the browser after rendering, so the first render is stacked
 * and each change of the arrangement takes a server round trip. CSS can not
 * do this in the browser for a layout defined in Java, as inline styles can
 * not hold container queries.
 * </p>
 *
 * @param <R> an enum of the regions, in reading order
 */
@SuppressWarnings("deprecation")
public abstract class RegionGrid<R extends Enum<R>> extends CssGrid {

    private final Map<R, Component> components;
    private int stackBelow;
    private Boolean stacked;
    private boolean observingSize;

    protected RegionGrid(Class<R> regionType) {
        this.components = new EnumMap<>(regionType);
        setWidthFull();
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        if (!observingSize) {
            // registered on attach, as subclass fields are not yet set in the constructor
            observingSize = true;
            Signal.effect(this, () -> {
                int width = getElement().sizeSignal().get().width();
                boolean narrow = stackBelow > 0 && width < stackBelow;
                if (stacked == null || stacked != narrow) {
                    stacked = narrow;
                    arrange(narrow);
                }
            });
        }
    }

    /**
     * Sets the component of a region, replacing the previous one.
     *
     * @param region    the region
     * @param component the component, or null to empty the region
     */
    protected void setRegion(R region, Component component) {
        Component old = components.remove(region);
        if (old != null) {
            remove(old);
        }
        if (component != null) {
            components.put(region, component);
            // keep the DOM in reading order
            int index = (int) components.keySet().stream()
                    .filter(r -> r.ordinal() < region.ordinal()).count();
            addComponentAtIndex(index, component);
            getCell(component).withArea(areaOf(region));
        }
        arrange(isStacked());
    }

    /**
     * @param region the region
     * @return the component in the region, if any
     */
    protected Optional<Component> getRegion(R region) {
        return Optional.ofNullable(components.get(region));
    }

    /**
     * @param region the region
     * @return whether the region has a component
     */
    protected boolean hasRegion(R region) {
        return components.containsKey(region);
    }

    /**
     * @param region the region
     * @return the grid area of the region, named after the enum constant
     */
    protected static Area areaOf(Enum<?> region) {
        return new Area(region.name().toLowerCase(Locale.ROOT));
    }

    /**
     * Stacks the regions to a single column when this layout is narrower than
     * the given width, e.g. on a phone.
     *
     * @param pixels the width in CSS pixels, or 0 to never stack
     */
    public void setStackBelow(int pixels) {
        this.stackBelow = pixels;
        stacked = null; // re-evaluated by the size effect
        arrange(isStacked());
    }

    /**
     * @return the width below which the layout stacks, 0 if it never does
     */
    public int getStackBelow() {
        return stackBelow;
    }

    /**
     * @return whether the regions are currently stacked to a single column
     */
    public boolean isStacked() {
        if (stackBelow <= 0) {
            return false;
        }
        // before the browser has reported a size, assume narrow
        return stacked == null || stacked;
    }

    /**
     * Writes the column and row templates and the template areas for the
     * regions that currently have a component.
     *
     * @param stacked true if the regions should go to a single column
     */
    protected abstract void arrange(boolean stacked);
}
