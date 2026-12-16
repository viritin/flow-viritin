package org.vaadin.firitin.layouts.gridsystems.patterns;

import com.vaadin.flow.component.Component;
import org.vaadin.firitin.components.cssgrid.CssGrid;

/**
 * A grid of equally sized cards, e.g. products, blog posts or team members.
 * The grid takes the full width of its parent by default.
 * <p>
 * By default the row holds as many cards as fit, each at least
 * {@value #DEFAULT_MINIMUM_CARD_WIDTH} wide, and the cards share the width
 * that is left. The browser picks the number of columns from the width of
 * the grid itself, so there are no breakpoints and no server round trips.
 * Alternatively, {@link #setFixedColumns(int)} gives a fixed number of
 * columns.
 * </p>
 * <pre>{@code
 * CardGrid products = new CardGrid();
 * products.setMaxColumns(4);
 * products.add(productCards);
 * }</pre>
 * <p>
 * Use the grid's gap, not margins on the cards, to space them; the default
 * gap comes from the theme.
 * </p>
 */
@SuppressWarnings("deprecation")
public class CardGrid extends CssGrid {

    /** The minimum card width used unless another is set. */
    public static final String DEFAULT_MINIMUM_CARD_WIDTH = "280px";

    /** The gap between cards used unless another is set. */
    public static final String DEFAULT_GAP = "var(--vaadin-gap-l, 1.5rem)";

    private String minimumCardWidth = DEFAULT_MINIMUM_CARD_WIDTH;
    private int maxColumns;
    private int fixedColumns;
    private EmptyColumns emptyColumns = EmptyColumns.KEEP;

    /**
     * Creates an empty card grid with responsive columns.
     */
    public CardGrid() {
        setWidthFull();
        setGap(DEFAULT_GAP);
        updateColumns();
    }

    /**
     * Creates a card grid with responsive columns and the given cards.
     *
     * @param cards the cards
     */
    public CardGrid(Component... cards) {
        this();
        add(cards);
    }

    /**
     * Sets the width under which a card never shrinks; a narrower row holds
     * fewer cards. On a screen narrower than this, the single card shrinks
     * to fit.
     *
     * @param minimumCardWidth a CSS length, e.g. "280px" or "18rem"
     */
    public void setMinimumCardWidth(String minimumCardWidth) {
        this.minimumCardWidth = minimumCardWidth;
        updateColumns();
    }

    public String getMinimumCardWidth() {
        return minimumCardWidth;
    }

    /**
     * Limits the number of cards in a row, e.g. to keep cards from getting
     * too small on a wide screen.
     *
     * @param maxColumns the maximum number of columns, 0 for no limit
     */
    public void setMaxColumns(int maxColumns) {
        this.maxColumns = maxColumns;
        updateColumns();
    }

    public int getMaxColumns() {
        return maxColumns;
    }

    /**
     * Uses the given number of equally wide columns, whatever the width.
     *
     * @param columns the number of columns, 0 to go back to responsive
     *                columns
     */
    public void setFixedColumns(int columns) {
        this.fixedColumns = columns;
        updateColumns();
    }

    public int getFixedColumns() {
        return fixedColumns;
    }

    /**
     * Sets what happens when there are fewer cards than fit in a row.
     * {@link EmptyColumns#KEEP KEEP} (the default) keeps the card width the
     * same as in full rows, {@link EmptyColumns#COLLAPSE COLLAPSE} stretches
     * the cards to use the whole row.
     *
     * @param emptyColumns keep or collapse the columns left empty
     */
    public void setEmptyColumns(EmptyColumns emptyColumns) {
        this.emptyColumns = emptyColumns;
        updateColumns();
    }

    public EmptyColumns getEmptyColumns() {
        return emptyColumns;
    }

    private void updateColumns() {
        if (fixedColumns > 0) {
            setColumnCount(fixedColumns);
        } else if (maxColumns > 0) {
            setResponsiveColumns(minimumCardWidth, maxColumns, emptyColumns);
        } else {
            setResponsiveColumns(minimumCardWidth, emptyColumns);
        }
    }
}
