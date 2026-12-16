package org.vaadin.firitin.components.cssgrid;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.dnd.DropTarget;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.dom.DomListenerRegistration;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.dom.Style;
import com.vaadin.flow.shared.Registration;
import org.vaadin.firitin.util.VStyle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * An EXPERIMENTAL css Grid based layout with a better typed Java API. Aim of this
 * class is to provide a helpful Java API for the raw css grid layout. Read more
 * about Css Grid from <a href="https://developer.mozilla.org/en-US/docs/Web/CSS/CSS_grid_layout/Basic_concepts_of_grid_layout">MDN</a>.
 * <p>
 *     The components added to this layout are the "cells" and how they are
 *     laid out can be further configure with the {@link GridCell} returned by
 *     the {@link #add(Component)} method. The same {@link GridCell} is available
 *     later via {@link #getCell(Component)}, e.g. to move or resize a component
 *     that is already in the layout.
 * </p>
 * <p>
 *     Grid lines count from 1, like in CSS. Negative values count from the end,
 *     so {@code withColumns(1, -1)} spans all explicit columns.
 * </p>
 * @deprecated Early version of this class, there might still be some backwards incompatible
 * changes. Please provide your feedback, even if this "just works".
 */
@Deprecated(forRemoval = false)
@StyleSheet("context://assets/org/vaadin/firitin/components/css-grid.css")
public class CssGrid extends Div {

    /**
     * A custom property that holds the column gap, so that the column
     * templates built by {@link #setResponsiveColumns(String, int)} can
     * subtract the gaps from the available width.
     */
    static final String COLUMN_GAP_PROPERTY = "--viritin-cssgrid-column-gap";

    static final String BREAKOUT_CLASS = "viritin-cssgrid-breakout";

    /** Resolves the direct child of the grid that contains the event target. */
    private static final String CHILD_JS = """
            (function() {
              let t = event.target;
              while (t && t.parentElement !== element) { t = t.parentElement; }
              return t;
            })()""";

    private DomListenerRegistration clickRegistration;
    private int clickListeners;
    private DomListenerRegistration dropRegistration;
    private int dropListeners;

    /**
     * Values for the {@code grid-auto-flow} property, which controls how
     * components without an explicit position are placed.
     */
    public enum AutoFlow {
        /** Fills rows one by one (the default). */
        ROW("row"),
        /** Fills columns one by one. */
        COLUMN("column"),
        /**
         * Fills rows, but lets later components fill holes left by earlier,
         * larger ones ("dense packing"). Changes the visual order only, screen
         * readers and keyboard navigation still follow the DOM order.
         */
        ROW_DENSE("row dense"),
        /** Like {@link #ROW_DENSE}, but fills columns. */
        COLUMN_DENSE("column dense");

        private final String value;

        AutoFlow(String value) {
            this.value = value;
        }

        public String getValue() {
            return value;
        }

        static AutoFlow of(String value) {
            if (value == null) {
                return null;
            }
            String normalized = value.trim().replaceAll("\\s+", " ");
            if (normalized.equals("dense")) {
                return ROW_DENSE;
            }
            for (AutoFlow f : values()) {
                if (f.value.equals(normalized)) {
                    return f;
                }
            }
            return null;
        }
    }

    /**
     * What a responsive column template ({@link #setResponsiveColumns(String, EmptyColumns)})
     * does with the columns that would fit, but have no components, e.g.
     * three cards in a row that has room for four.
     */
    public enum EmptyColumns {
        /**
         * Keeps the empty columns, so all components keep the same width
         * however many there are. Good for a gallery or a shelf that fills
         * up over time. CSS {@code repeat(auto-fill, ...)}.
         */
        KEEP("auto-fill"),
        /**
         * Collapses the empty columns, so the components stretch to fill the
         * row. Good for a few cards that should use the whole width. CSS
         * {@code repeat(auto-fit, ...)}.
         */
        COLLAPSE("auto-fit");

        private final String repeatKeyword;

        EmptyColumns(String repeatKeyword) {
            this.repeatKeyword = repeatKeyword;
        }
    }

    /**
     * Values for the {@code justify-self} (component) and {@code justify-items}
     * (layout) properties, which align components horizontally (in the inline
     * direction) inside their grid area.
     */
    public enum Justify {
        AUTO, NORMAL, STRETCH, START, END, CENTER, SELF_START, SELF_END, LEFT, RIGHT, BASELINE;

        public String getValue() {
            return name().toLowerCase(Locale.ROOT).replace('_', '-');
        }

        static Justify of(String value) {
            if (value == null) {
                return null;
            }
            for (Justify j : values()) {
                if (j.getValue().equals(value.trim())) {
                    return j;
                }
            }
            return null;
        }
    }

    /**
     * Constructs a css grid layout with given number of equally
     * sized columns.
     *
     * @param columns the number of columns to create.
     */
    public CssGrid(int columns) {
        this();
        setColumnCount(columns);
    }

    public CssGrid() {
        getStyle().setDisplay(Style.Display.GRID);
    }

    private VStyle vstyle() {
        return VStyle.wrap(getStyle());
    }

    /**
     * Sets the given number of equally wide columns ({@code repeat(n, 1fr)}).
     *
     * @param columns the number of columns
     */
    public void setColumnCount(int columns) {
        if (columns < 1) {
            throw new IllegalArgumentException("A grid has at least one column, was " + columns);
        }
        setTemplateColumns("repeat(%s, 1fr)".formatted(columns));
    }

    /**
     * Sets as many columns as fit, each at least the given width. The columns
     * share the width that is left. The browser computes the number of
     * columns, based on the width of the layout itself, so no server round
     * trip or breakpoints are needed. If the layout is narrower than the
     * minimum width, the single column shrinks to fit.
     *
     * @param minimumColumnWidth a CSS length, e.g. "240px" or "15rem"
     */
    public void setResponsiveColumns(String minimumColumnWidth) {
        setResponsiveColumns(minimumColumnWidth, EmptyColumns.KEEP);
    }

    /**
     * Like {@link #setResponsiveColumns(String)}, but also says what happens
     * when there are fewer components than columns would fit: keep the
     * empty columns, or stretch the components to fill the row.
     *
     * @param minimumColumnWidth a CSS length, e.g. "240px" or "15rem"
     * @param emptyColumns       keep or collapse the columns left empty
     */
    public void setResponsiveColumns(String minimumColumnWidth, EmptyColumns emptyColumns) {
        setTemplateColumns("repeat(%s, minmax(min(100%%, %s), 1fr))"
                .formatted(emptyColumns.repeatKeyword, minimumColumnWidth));
    }

    /**
     * Like {@link #setResponsiveColumns(String)}, but with at most the given
     * number of columns.
     * <p>
     * The column gap is subtracted from the available width in the browser,
     * so the gap must be set with {@link #setGap(String)} or
     * {@link #setColumnGap(String)} (a gap set by a stylesheet is not known
     * here, and with such the layout may show one column less than the
     * maximum).
     * </p>
     *
     * @param minimumColumnWidth a CSS length, e.g. "240px" or "15rem"
     * @param maxColumns         the maximum number of columns
     */
    public void setResponsiveColumns(String minimumColumnWidth, int maxColumns) {
        setResponsiveColumns(minimumColumnWidth, maxColumns, EmptyColumns.KEEP);
    }

    /**
     * Like {@link #setResponsiveColumns(String, int)}, but also says what
     * happens when there are fewer components than columns would fit.
     *
     * @param minimumColumnWidth a CSS length, e.g. "240px" or "15rem"
     * @param maxColumns         the maximum number of columns
     * @param emptyColumns       keep or collapse the columns left empty
     * @see #setResponsiveColumns(String, EmptyColumns)
     */
    public void setResponsiveColumns(String minimumColumnWidth, int maxColumns, EmptyColumns emptyColumns) {
        if (maxColumns < 1) {
            throw new IllegalArgumentException("maxColumns must be at least 1, was " + maxColumns);
        }
        String min;
        if (maxColumns > 1) {
            // A column is never narrower than 1/max of the width the gaps leave
            min = "max(min(100%%, %s), (100%% - %d * var(%s, 0px)) / %d)"
                    .formatted(minimumColumnWidth, maxColumns - 1, COLUMN_GAP_PROPERTY, maxColumns);
        } else {
            min = "100%";
        }
        setTemplateColumns("repeat(%s, minmax(%s, 1fr))".formatted(emptyColumns.repeatKeyword, min));
    }

    /**
     * Sets up a "breakout" layout, typical for articles: content stays in a
     * readable middle column, while selected components span the full width
     * with {@link GridCell#withFullBleed()}. Components without an explicit
     * column go to the middle column (by a default from a stylesheet, which
     * any {@link GridCell} placement overrides), one per row.
     * <p>
     * The columns have named lines {@code full-start}, {@code content-start},
     * {@code content-end} and {@code full-end}, that can also be used with
     * {@link GridCell#withColumns(String, String)}.
     * </p>
     *
     * @param contentMaxWidth the maximum width of the middle column, e.g. "40rem"
     * @param minimumMargin   the space kept on both sides of the middle column
     *                        on narrow screens, e.g. "1rem"
     */
    public void setBreakoutColumns(String contentMaxWidth, String minimumMargin) {
        setTemplateColumns("[full-start] minmax(0, 1fr) [content-start] min(%s, 100%% - 2 * %s) [content-end] minmax(0, 1fr) [full-end]"
                .formatted(contentMaxWidth, minimumMargin));
        addClassName(BREAKOUT_CLASS);
    }

    /**
     * Makes this grid use the column tracks of the grid it is in (CSS
     * subgrid), e.g. to line up labels and values in separate cards. Place
     * this grid to span the parent's columns, e.g. with
     * {@code parent.add(this).withFullWidth()}.
     */
    public void setSubgridColumns() {
        setTemplateColumns("subgrid");
    }

    /**
     * Makes this grid use the row tracks of the grid it is in (CSS subgrid),
     * e.g. to line up headers and footers of cards in the same row. Make
     * this grid span the parent's rows with
     * {@link GridCell#withRowSpan(int)}.
     */
    public void setSubgridRows() {
        setTemplateRows("subgrid");
    }

    /**
     * Adds a listener that is notified when the grid is clicked, with the
     * column and row under the pointer, also when an empty cell is clicked.
     *
     * @param listener the listener
     * @return a registration to remove the listener
     */
    public Registration addCellClickListener(ComponentEventListener<CellClickEvent> listener) {
        if (clickRegistration == null) {
            clickRegistration = getElement().addEventListener("click", e -> {
                GridTracks tracks = GridTracks.of(e.getEventData().get(GridTracks.JS));
                Component child = e.getEventDataElement(CHILD_JS)
                        .flatMap(Element::getComponent).orElse(null);
                fireEvent(new CellClickEvent(this, tracks, child));
            });
            clickRegistration.addEventData(GridTracks.JS);
            clickRegistration.addEventDataElement(CHILD_JS);
        }
        clickListeners++;
        Registration r = addListener(CellClickEvent.class, listener);
        return Registration.once(() -> {
            r.remove();
            if (--clickListeners == 0) {
                clickRegistration.remove();
                clickRegistration = null;
            }
        });
    }

    /**
     * Makes the grid a drop target and adds a listener that is notified when
     * something is dropped on it, with the column and row under the pointer.
     * Use {@link com.vaadin.flow.component.dnd.DragSource} to make components
     * draggable.
     *
     * @param listener the listener
     * @return a registration to remove the listener, the grid stops being a
     * drop target when the last listener is removed
     */
    public Registration addCellDropListener(ComponentEventListener<CellDropEvent> listener) {
        if (dropRegistration == null) {
            DropTarget.configure(this, true);
            dropRegistration = getElement().addEventListener("drop", e -> {
                GridTracks tracks = GridTracks.of(e.getEventData().get(GridTracks.JS));
                Component dragSource = getUI().map(ui -> ui.getActiveDragSourceComponent()).orElse(null);
                fireEvent(new CellDropEvent(this, tracks, dragSource));
            });
            dropRegistration.addEventData(GridTracks.JS);
        }
        dropListeners++;
        Registration r = addListener(CellDropEvent.class, listener);
        return Registration.once(() -> {
            r.remove();
            if (--dropListeners == 0) {
                dropRegistration.remove();
                dropRegistration = null;
                DropTarget.configure(this, false);
            }
        });
    }

    public void setTemplateColumns(String... templateColumns) {
        // the default column of the breakout layout only works with its named lines
        removeClassName(BREAKOUT_CLASS);
        vstyle().setGridTemplateColumns(String.join(" ", templateColumns));
    }

    /**
     * @return the grid-template-columns value, or null if not set
     */
    public String getTemplateColumns() {
        return getStyle().get("grid-template-columns");
    }

    public void setTemplateRows(String... templateRows) {
        vstyle().setGridTemplateRows(String.join(" ", templateRows));
    }

    /**
     * @return the grid-template-rows value, or null if not set
     */
    public String getTemplateRows() {
        return getStyle().get("grid-template-rows");
    }

    /**
     * Returns the {@link GridCell} of a component in this layout, to change
     * its position, span or alignment after it has been added.
     *
     * @param component a component in this layout
     * @return the cell of the component
     * @throws IllegalArgumentException if the component is not a child of this layout
     */
    public GridCell getCell(Component component) {
        Objects.requireNonNull(component, "component");
        if (!component.getParent().map(p -> p == this).orElse(false)) {
            throw new IllegalArgumentException("The component is not in this CssGrid");
        }
        return new GridCell(component);
    }

    public GridCell add(Component component) {
        super.add(component);
        return new GridCell(component);
    }

    /**
     * Adds the given components to the grid, to the next free cells.
     *
     * @param components the components to add
     */
    @Override
    public void add(Component... components) {
        for (Component c : components) {
            add(c);
        }
    }

    public void add(Object... texts) {
        for(Object o : texts) {
            if (o instanceof Component c) {
                add(c);
            } else {
                add(o.toString());
            }
        }
    }

    @Override
    public void add(String text) {
        super.add(new Div(text));
    }

    /**
     * Sets the gap between rows and columns.
     *
     * @param gap a CSS length, or two lengths, row gap first ("1rem 2rem")
     */
    public void setGap(String gap) {
        getStyle().setGap(gap);
        getStyle().remove("row-gap");
        getStyle().remove("column-gap");
        if (gap == null) {
            getStyle().remove(COLUMN_GAP_PROPERTY);
        } else {
            List<String> parts = splitTopLevel(gap);
            getStyle().set(COLUMN_GAP_PROPERTY, parts.size() > 1 ? parts.get(1) : gap);
        }
    }

    /**
     * @return the gap value set by {@link #setGap(String)}, or null if not set
     */
    public String getGap() {
        return getStyle().get("gap");
    }

    public void setAutoRows(String autoRows) {
        vstyle().setGridAutoRows(autoRows);
    }

    public String getAutoRows() {
        return getStyle().get("grid-auto-rows");
    }

    /**
     * Sets the size of implicitly created columns (grid-auto-columns).
     *
     * @param autoColumns the size(s) of the implicit columns
     */
    public void setAutoColumns(String autoColumns) {
        vstyle().setGridAutoColumns(autoColumns);
    }

    public String getAutoColumns() {
        return getStyle().get("grid-auto-columns");
    }

    /**
     * Sets how components without an explicit position are placed
     * (grid-auto-flow). E.g. {@link AutoFlow#ROW_DENSE} lets later components
     * fill holes that large components leave.
     *
     * @param autoFlow the auto flow, null to remove (browser default "row")
     */
    public void setAutoFlow(AutoFlow autoFlow) {
        if (autoFlow == null) {
            getStyle().remove("grid-auto-flow");
        } else {
            vstyle().setGridAutoFlow(autoFlow.getValue());
        }
    }

    /**
     * @return the auto flow, or null if not set (browser default is "row")
     */
    public AutoFlow getAutoFlow() {
        return AutoFlow.of(getStyle().get("grid-auto-flow"));
    }

    public void setColumnGap(String columnGap) {
        getStyle().remove("grid-column-gap"); // legacy name, used by earlier versions
        if (columnGap == null) {
            getStyle().remove("column-gap");
            getStyle().remove(COLUMN_GAP_PROPERTY);
        } else {
            vstyle().setColumnGap(columnGap);
            getStyle().set(COLUMN_GAP_PROPERTY, columnGap);
        }
    }

    public String getColumnGap() {
        return getStyle().get("column-gap");
    }

    public void setRowGap(String rowGap) {
        getStyle().remove("grid-row-gap"); // legacy name, used by earlier versions
        vstyle().setRowGap(rowGap);
    }

    public String getRowGap() {
        return getStyle().get("row-gap");
    }

    /**
     * Sets the default horizontal alignment of components inside their grid
     * areas (justify-items). Can be overridden per component with
     * {@link GridCell#withJustifySelf(Justify)}.
     *
     * @param justifyItems the alignment, null to remove
     */
    public void setJustifyItems(Justify justifyItems) {
        if (justifyItems == null) {
            getStyle().remove("justify-items");
        } else {
            vstyle().setJustifyItems(justifyItems.getValue());
        }
    }

    public Justify getJustifyItems() {
        return Justify.of(getStyle().get("justify-items"));
    }

    /**
     * Sets the default vertical alignment of components inside their grid
     * areas (align-items). Can be overridden per component with
     * {@link GridCell#withAlignSelf(Style.AlignSelf)}.
     *
     * @param alignItems the alignment, null to remove
     */
    public void setAlignItems(Style.AlignItems alignItems) {
        getStyle().setAlignItems(alignItems);
    }

    /**
     * @return the raw align-items value, or null if not set
     */
    public String getAlignItems() {
        return getStyle().get("align-items");
    }

    /**
     *
     * @param rows the template areas defined as raw string
     * @deprecated consider using the better typed version {@link #setTemplateAreas(Row...)}
     */
    @Deprecated(forRemoval = false)
    public void setTemplateAreas(String... rows) {
        vstyle().setGridTemplateAreas(
        "\"" + String.join("\" \"", rows) + "\""
        );
    }

    public void setTemplateAreas(Row... rows) {
        vstyle().setGridTemplateAreas(
                String.join(" ", Arrays.stream(rows).map(Row::toCss).toList())
        );
    }

    /**
     * @return the raw grid-template-areas value, or null if not set
     */
    public String getTemplateAreas() {
        return getStyle().get("grid-template-areas");
    }

    /**
     * Splits a CSS value by whitespace, but not inside parentheses, e.g.
     * "calc(1rem + 2px) 3px" -> ["calc(1rem + 2px)", "3px"].
     */
    static List<String> splitTopLevel(String value) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        for (char c : value.trim().toCharArray()) {
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            }
            if (Character.isWhitespace(c) && depth == 0) {
                if (!current.isEmpty()) {
                    parts.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }
        if (!current.isEmpty()) {
            parts.add(current.toString());
        }
        return parts;
    }

    /**
     * A helper class to customize Css grid specific features of a component
     * added to the {@link CssGrid}. Get one from {@link CssGrid#add(Component)}
     * or later from {@link CssGrid#getCell(Component)}.
     * <p>
     * This class essentially proxies inline styles for the wrapped component.
     * The position is written with the longhand properties
     * (grid-column-start, grid-column-end, grid-row-start, grid-row-end), so
     * position and span can be combined freely, e.g.
     * {@code withColumn(2).withColumnSpan(3)}.
     * </p>
     */
    public static class GridCell {

        private static final String COLUMN_START = "grid-column-start";
        private static final String COLUMN_END = "grid-column-end";
        private static final String ROW_START = "grid-row-start";
        private static final String ROW_END = "grid-row-end";

        private final Component component;

        private GridCell(Component component) {
            this.component = component;
        }

        /**
         * @return the component this cell configures
         */
        public Component getComponent() {
            return component;
        }

        private VStyle style() {
            return VStyle.wrap(component.getStyle());
        }

        /**
         * Removes shorthands that would conflict with the longhands this
         * class writes (set by {@link #withArea(String)}, by earlier versions
         * or by hand).
         */
        private void clearShorthands() {
            style().remove("grid-column");
            style().remove("grid-row");
            style().remove("grid-area");
        }

        private static boolean isSpan(String value) {
            return value != null && value.trim().startsWith("span");
        }

        /**
         * Places the component to the given column. A span set with
         * {@link #withColumnSpan(int)} is kept, otherwise the component
         * occupies one column.
         *
         * @param column the column line where the component starts, from 1
         * @return this, for chaining
         */
        public GridCell withColumn(int column) {
            String start = style().get(COLUMN_START);
            String end = style().get(COLUMN_END);
            clearShorthands();
            if (isSpan(start)) {
                // span written to start by earlier versions, move to end
                end = start;
            }
            style().setGridColumnStart(String.valueOf(column));
            if (isSpan(end)) {
                style().setGridColumnEnd(end);
            } else {
                style().remove(COLUMN_END);
            }
            return this;
        }

        public GridCell withColumns(int startColumn, int endColumn) {
            clearShorthands();
            style().setGridColumnStart(String.valueOf(startColumn));
            style().setGridColumnEnd(String.valueOf(endColumn));
            return this;
        }

        /**
         * Places the component between named column lines, e.g.
         * {@code withColumns("content-start", "content-end")}. With an area
         * name, e.g. {@code withColumns("content", "content")}, the browser
         * uses the lines {@code content-start} and {@code content-end}.
         *
         * @param startLine the name of the start line
         * @param endLine   the name of the end line
         * @return this, for chaining
         */
        public GridCell withColumns(String startLine, String endLine) {
            clearShorthands();
            style().setGridColumnStart(startLine);
            style().setGridColumnEnd(endLine);
            return this;
        }

        /**
         * Places the component between named row lines.
         *
         * @param startLine the name of the start line
         * @param endLine   the name of the end line
         * @return this, for chaining
         * @see #withColumns(String, String)
         */
        public GridCell withRows(String startLine, String endLine) {
            clearShorthands();
            style().setGridRowStart(startLine);
            style().setGridRowEnd(endLine);
            return this;
        }

        /**
         * In a grid set up with {@link CssGrid#setBreakoutColumns(String, String)},
         * makes the component span the full width of the grid.
         *
         * @return this, for chaining
         */
        public GridCell withFullBleed() {
            return withColumns("full-start", "full-end");
        }

        /**
         * In a grid set up with {@link CssGrid#setBreakoutColumns(String, String)},
         * puts the component to the middle column. This is the default, so
         * only needed to move a component back from {@link #withFullBleed()}.
         *
         * @return this, for chaining
         */
        public GridCell withContentColumn() {
            return withColumns("content-start", "content-end");
        }

        public GridCell withRows(int startRow, int endRow) {
            clearShorthands();
            style().setGridRowStart(String.valueOf(startRow));
            style().setGridRowEnd(String.valueOf(endRow));
            return this;
        }

        /**
         * Places the component to the given row. A span set with
         * {@link #withRowSpan(int)} is kept, otherwise the component
         * occupies one row.
         *
         * @param row the row line where the component starts, from 1
         * @return this, for chaining
         */
        public GridCell withRow(int row) {
            String start = style().get(ROW_START);
            String end = style().get(ROW_END);
            clearShorthands();
            if (isSpan(start)) {
                end = start;
            }
            style().setGridRowStart(String.valueOf(row));
            if (isSpan(end)) {
                style().setGridRowEnd(end);
            } else {
                style().remove(ROW_END);
            }
            return this;
        }

        /**
         * Makes the component span the given number of rows. A start row set
         * with {@link #withRow(int)} is kept, otherwise the browser places the
         * component.
         *
         * @param numberRows the number of rows to span
         * @return this, for chaining
         */
        public GridCell withRowSpan(int numberRows) {
            String start = style().get(ROW_START);
            clearShorthands();
            if (isSpan(start)) {
                style().remove(ROW_START);
            }
            style().setGridRowEnd("span " + numberRows);
            return this;
        }

        /**
         * Makes the component span the given number of columns. A start
         * column set with {@link #withColumn(int)} is kept, otherwise the
         * browser places the component.
         *
         * @param numberColumns the number of columns to span
         * @return this, for chaining
         */
        public GridCell withColumnSpan(int numberColumns) {
            String start = style().get(COLUMN_START);
            clearShorthands();
            if (isSpan(start)) {
                style().remove(COLUMN_START);
            }
            style().setGridColumnEnd("span " + numberColumns);
            return this;
        }

        /**
         * Makes the component span from the first to the last explicit
         * column line ({@code withColumns(1, -1)}).
         *
         * @return this, for chaining
         */
        public GridCell withFullWidth() {
            return withColumns(1, -1);
        }

        /**
         * @deprecated use {@link #withAlignSelf(Style.AlignSelf)}, same thing
         * with a name matching the CSS property
         */
        @Deprecated
        public GridCell withAlign(Style.AlignSelf align) {
            return withAlignSelf(align);
        }

        /**
         * Aligns the component vertically (in the block direction) inside
         * its grid area.
         *
         * @param align the alignment, null to remove
         * @return this, for chaining
         */
        public GridCell withAlignSelf(Style.AlignSelf align) {
            style().setAlignSelf(align);
            return this;
        }

        /**
         * @deprecated JustifyContent contains values not valid for
         * justify-self and misses some that are, use {@link #withJustifySelf(Justify)}
         */
        @Deprecated
        public GridCell withJustifySelf(Style.JustifyContent align) {
            if (align == null) {
                style().remove("justify-self");
            } else {
                style().setJustifySelf(align.name().toLowerCase(Locale.ROOT).replace('_', '-'));
            }
            return this;
        }

        /**
         * Aligns the component horizontally (in the inline direction) inside
         * its grid area.
         *
         * @param justify the alignment, null to remove
         * @return this, for chaining
         */
        public GridCell withJustifySelf(Justify justify) {
            if (justify == null) {
                style().remove("justify-self");
            } else {
                style().setJustifySelf(justify.getValue());
            }
            return this;
        }

        public GridCell withArea(String areaName) {
            style().remove(COLUMN_START);
            style().remove(COLUMN_END);
            style().remove(ROW_START);
            style().remove(ROW_END);
            style().remove("grid-column");
            style().remove("grid-row");
            style().setGridArea(areaName);
            return this;
        }

        public GridCell withArea(Area area) {
            return withArea(area.name());
        }

        /** @return grid-column-start, or null if not set */
        public String getColumnStart() {
            return style().get(COLUMN_START);
        }

        /** @return grid-column-end, or null if not set */
        public String getColumnEnd() {
            return style().get(COLUMN_END);
        }

        /** @return grid-row-start, or null if not set */
        public String getRowStart() {
            return style().get(ROW_START);
        }

        /** @return grid-row-end, or null if not set */
        public String getRowEnd() {
            return style().get(ROW_END);
        }

        /** @return grid-area, or null if not set */
        public String getArea() {
            return style().get("grid-area");
        }

        /** @return justify-self, or null if not set or not a {@link Justify} value */
        public Justify getJustifySelf() {
            return Justify.of(style().get("justify-self"));
        }

        /** @return the raw align-self value, or null if not set */
        public String getAlignSelf() {
            return style().get("align-self");
        }
    }

}
