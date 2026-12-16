package org.vaadin.firitin.components.grid;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.grid.FooterRow;
import com.vaadin.flow.component.grid.HeaderRow;
import com.vaadin.flow.dom.Element;

import java.text.MessageFormat;
import java.util.List;

/**
 * A Grid which uses "traditional" paging, instead of the lazy loading while
 * scrolling commonly used in Vaadin apps.
 * <p>
 * The paging state and the navigation UI live in a {@link PaginationBar},
 * shown in a header and/or footer row spanning all columns (see
 * {@link #setPaginationBarMode(PaginationBarMode)}). The bar is available via
 * {@link #getPaginationBar()}, e.g. to add custom actions next to the
 * navigation buttons. A customised bar can be given with
 * {@link #setPaginationBar(PaginationBar)}, or subclasses can override
 * {@link #createPaginationBar()}.
 *
 * @param <T> the the of row shown in the grid
 * @author mstahv
 */
public class PagingGrid<T> extends VGrid<T> {

    private PaginationBarMode paginationBarMode = PaginationBarMode.TOP;
    private PagingDataProvider<T> dataProvider;
    private PaginationBar<T> paginationBar;
    private PaginationBar<T> secondaryBar;
    private HeaderRow.HeaderCell headerCell;
    private FooterRow.FooterCell footerCell;

    public PagingGrid() {
        super();
        init(10);
    }

    public PagingGrid(Class<T> beanType) {
        super(beanType);
        init(10);
    }

    public PagingGrid(Class<T> beanType, boolean autoCreateColumns) {
        super(beanType, autoCreateColumns);
        init(10);
    }

    public PagingGrid(int pageSize) {
        super(pageSize);
        init(pageSize);
    }

    private void init(int pageSize) {
        addSortListener(event -> {
            if (dataProvider != null) {
                // up to the implementation to read sort order from the grid
                getPaginationBar().refresh();
            }
        });
        setPageSize(pageSize);
        setAllRowsVisible(true);
        // columns may have been added only after setting the data provider
        addAttachListener(e -> {
            if (dataProvider != null && headerCell == null && footerCell == null) {
                preparePaginationBar();
            }
        });
    }

    /**
     * Sets where the pagination bar is shown. The default is TOP.
     *
     * @param value the mode
     */
    public void setPaginationBarMode(PaginationBarMode value) {
        if (paginationBarMode != value) {
            paginationBarMode = value;
            if (dataProvider != null) {
                preparePaginationBar();
            }
        }
    }

    public PaginationBarMode getPaginationBarMode() {
        return paginationBarMode;
    }

    /**
     * @return the pagination bar, which holds the paging state (current page,
     * total results...) and the navigation UI. In {@link PaginationBarMode#BOTH}
     * mode this is the top bar; the bottom bar mirrors it.
     */
    public PaginationBar<T> getPaginationBar() {
        if (paginationBar == null) {
            setPaginationBar(createPaginationBar());
        }
        return paginationBar;
    }

    /**
     * Replaces the pagination bar, e.g. with a customised subclass. The grid
     * configures the bar to show the fetched pages in this grid and to use the
     * grid's page size and data provider.
     *
     * @param bar the new bar
     */
    public void setPaginationBar(PaginationBar<T> bar) {
        PaginationBar<T> old = paginationBar;
        paginationBar = bar;
        bar.setPageConsumer(this::setItems);
        bar.setPageSize(getPageSize());
        if (old != null) {
            bar.setStatusMessage(old.getStatusMessage());
        }
        if (dataProvider != null) {
            bar.setPageProvider(dataProvider);
        }
        if (headerCell != null || footerCell != null) {
            preparePaginationBar();
        }
    }

    /**
     * Creates the pagination bar. Override to use a customised bar.
     *
     * @return a new pagination bar
     */
    protected PaginationBar<T> createPaginationBar() {
        return new PaginationBar<>();
    }

    /**
     * Creates the secondary pagination bar used in
     * {@link PaginationBarMode#BOTH} mode, which mirrors the primary bar.
     * Override to use a customised bar.
     *
     * @param primary the primary bar
     * @return a new pagination bar mirroring the primary one
     */
    protected PaginationBar<T> createSecondaryPaginationBar(PaginationBar<T> primary) {
        return new PaginationBar<>(primary);
    }

    /**
     * Places the pagination bar(s) to the header and/or footer, according to
     * the current {@link PaginationBarMode}.
     */
    protected void preparePaginationBar() {
        if (getColumns().isEmpty()) {
            // no columns yet, the bar is placed when attached
            return;
        }
        PaginationBar<T> bar = getPaginationBar();
        boolean header = paginationBarMode != PaginationBarMode.BOTTOM;
        boolean footer = paginationBarMode != PaginationBarMode.TOP;
        if (paginationBarMode == PaginationBarMode.BOTH) {
            if (secondaryBar == null || secondaryBar.getPrimary() != bar) {
                secondaryBar = createSecondaryPaginationBar(bar);
            }
        } else {
            secondaryBar = null;
        }
        // Clear unused cells first, so that a bar moving between header and
        // footer is not in two cells at once.
        // TODO remove the row instead when this gets fixed
        // https://github.com/vaadin/flow-components/issues/1538
        if (!header && headerCell != null) {
            headerCell.setComponent(null);
        }
        if (!footer && footerCell != null) {
            footerCell.setComponent(null);
        }
        if (header) {
            addToHeader();
        }
        if (footer) {
            addToFooter();
        }
    }

    protected void addToFooter() {
        PaginationBar<T> bar = secondaryBar == null ? getPaginationBar() : secondaryBar;
        if (footerCell == null) {
            uglyHackToAllowJoiningFirstFooterRowCells();
            FooterRow footerRow = appendFooterRow();
            List<Column<T>> columns = getColumns();
            footerCell = columns.size() == 1
                    ? footerRow.getCell(columns.get(0))
                    : footerRow.join(columns.toArray(new Column[0]));
        }
        footerCell.setComponent(bar);
    }

    private void uglyHackToAllowJoiningFirstFooterRowCells() {
        if (getFooterRows().isEmpty()) {
            appendFooterRow();
            addClassName("paging-grid");
            Element style = new Element("style");
            style.setProperty("innerHTML", """
                    vaadin-grid.paging-grid::part(first-footer-row-cell) {
                       display: none;
                    }
                    """);
            UI.getCurrent().getElement().appendChild(style);
        }
    }

    protected void addToHeader() {
        if (headerCell == null) {
            if (getHeaderRows().isEmpty()) {
                // The first header row is reserved for column headers and
                // sort indicators, and its cells cannot be joined
                appendHeaderRow();
            }
            HeaderRow headerRow = prependHeaderRow();
            List<Column<T>> columns = getColumns();
            headerCell = columns.size() == 1
                    ? headerRow.getCell(columns.get(0))
                    : headerRow.join(columns.toArray(new Column[0]));
        }
        headerCell.setComponent(getPaginationBar());
    }

    public PagingDataProvider<T> getPagingDataProvider() {
        return dataProvider;
    }

    /**
     * Defines the way how data is fetched from the backend. To define the page
     * length, use {@link #setPageSize(int)} method. Resets the grid to the
     * first page and an unknown amount of results.
     *
     * @param provider the data provider that fetches data from the backend by pages.
     */
    public void setPagingDataProvider(PagingDataProvider<T> provider) {
        this.dataProvider = provider;
        preparePaginationBar();
        getPaginationBar().setPageProvider(provider);
    }

    /**
     * This method can optionally be used to define the size of the whole data set
     * on all pages. If size is defined, the pagination bar shows "jump to last
     * page" button and the status bar can report how many pages of results there
     * are in total.
     *
     * @param totalResults the amount of results
     */
    public void setTotalResults(long totalResults) {
        getPaginationBar().setTotalResults(totalResults);
    }

    @Override
    public void setPageSize(int pageSize) {
        super.setPageSize(pageSize);
        if (paginationBar != null) {
            paginationBar.setPageSize(pageSize);
        }
    }

    /**
     * Sets the message format used to format status text when the amount of
     * pages is unknown. Parameter 0 is current page, parameter 1 is page size.
     *
     * @param statusMessage the message
     */
    public void setStatusMessage(MessageFormat statusMessage) {
        getPaginationBar().setStatusMessage(statusMessage);
    }

    public enum PaginationBarMode {
        TOP, BOTTOM, BOTH
    }

    /**
     * Fetches pages for the grid.
     *
     * @param <T> the type of rows
     */
    public interface PagingDataProvider<T> extends PaginationBar.PageProvider<T> {

        /**
         * Returns one page from the database.
         *
         * @param page     the page number
         * @param pageSize the number of results on a page
         * @return the result list
         */
        @Override
        List<T> pageRequested(long page, int pageSize);
    }
}
