package org.vaadin.firitin.components.grid;

import com.vaadin.browserless.BrowserlessUIContext;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.grid.GridSortOrder;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import org.junit.jupiter.api.Test;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Browserless tests for {@link PagingGrid}. The grid is a composition of a
 * Grid and one or two pagination bars in a joined header/footer cell, so
 * these tests drive it through the bar's buttons and the grid's own API and
 * check what is shown: the rows of the current page and the state of the bar.
 * <p>
 * The bar is located from the component tree (not through internal fields),
 * so the tests stay valid when the internals are refactored.
 */
class PagingGridTest {

    public record Item(int id, String name) {
        Item(int id) {
            this(id, "Item " + id);
        }
    }

    /** A backend with the given amount of items, recording each page request. */
    static class Backend implements PagingGrid.PagingDataProvider<Item> {
        final List<Item> items;
        final List<Long> requestedPages = new ArrayList<>();
        Comparator<Item> order = Comparator.comparingInt(Item::id);

        Backend(int count) {
            items = IntStream.range(0, count).mapToObj(Item::new).toList();
        }

        @Override
        public List<Item> pageRequested(long page, int pageSize) {
            requestedPages.add(page);
            return items.stream().sorted(order)
                    .skip(page * pageSize).limit(pageSize).toList();
        }
    }

    private static PagingGrid<Item> newGrid() {
        PagingGrid<Item> grid = new PagingGrid<>(Item.class);
        return grid;
    }

    /** Runs the body with the grid attached to a browserless UI. */
    private static void inUI(PagingGrid<Item> grid, BiConsumer<BrowserlessUIContext, PagingGrid<Item>> body) {
        try (BrowserlessUIContext ui = BrowserlessUIContext.forComponent(() -> grid)) {
            body.accept(ui, grid);
        }
    }

    // ---- helpers to read the shown state -----------------------------------

    private static List<Integer> shownIds(PagingGrid<Item> grid) {
        return grid.getListDataView().getItems().map(Item::id).toList();
    }

    /** All pagination bars of the grid, header bar first. */
    private static List<HorizontalLayout> bars(BrowserlessUIContext ui, PagingGrid<Item> grid) {
        return ui.find(HorizontalLayout.class).from(grid)
                .withCondition(l -> l.getParent().filter(p -> p instanceof HorizontalLayout).isEmpty())
                .all();
    }

    private static HorizontalLayout bar(BrowserlessUIContext ui, PagingGrid<Item> grid) {
        List<HorizontalLayout> bars = bars(ui, grid);
        assertEquals(1, bars.size(), "expected exactly one pagination bar");
        return bars.get(0);
    }

    private static Button iconButton(Component bar, VaadinIcon icon) {
        String name = "vaadin:" + icon.name().toLowerCase().replace('_', '-');
        return bar.getChildren()
                .filter(c -> c instanceof Button b && b.getIcon() instanceof Icon i
                        && name.equals(i.getElement().getAttribute("icon")))
                .map(Button.class::cast)
                .findFirst().orElseThrow(() -> new AssertionError("No button " + name));
    }

    private static Button first(Component bar) {
        return iconButton(bar, VaadinIcon.FAST_BACKWARD);
    }

    private static Button previous(Component bar) {
        return iconButton(bar, VaadinIcon.BACKWARDS);
    }

    private static Button next(Component bar) {
        return iconButton(bar, VaadinIcon.FORWARD);
    }

    private static Button last(Component bar) {
        return iconButton(bar, VaadinIcon.FAST_FORWARD);
    }

    /** The status text, or null if it is not visible. */
    private static String status(BrowserlessUIContext ui, Component bar) {
        return ui.find(Span.class).from(bar).all().stream()
                .filter(Component::isVisible)
                .map(Span::getText)
                .findFirst().orElse(null);
    }

    /** Texts of the visible numbered page buttons. */
    private static List<String> pageButtons(BrowserlessUIContext ui, Component bar) {
        return ui.find(Button.class).from(bar).all().stream()
                .filter(b -> b.getText() != null && b.getText().matches("\\d+"))
                .filter(b -> b.getParent().map(Component::isVisible).orElse(false))
                .map(Button::getText)
                .toList();
    }

    private static Button pageButton(BrowserlessUIContext ui, Component bar, int number) {
        return ui.find(Button.class).from(bar).withText("" + number).single();
    }

    private static void click(BrowserlessUIContext ui, Button button) {
        ui.test(button).click();
    }

    // ---- tests -------------------------------------------------------------

    @Test
    void firstPageIsShownWithUnknownSize() {
        Backend backend = new Backend(35);
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(backend);

            assertEquals(IntStream.range(0, 10).boxed().toList(), shownIds(grid));
            HorizontalLayout bar = bar(ui, grid);
            assertEquals("Page 1, showing 10 results per page.", status(ui, bar));
            assertFalse(first(bar).isEnabled());
            assertFalse(previous(bar).isEnabled());
            assertTrue(next(bar).isEnabled());
            assertFalse(last(bar).isEnabled());
            assertTrue(pageButtons(ui, bar).isEmpty());
        });
    }

    @Test
    void nextAndPreviousMoveBetweenPages() {
        Backend backend = new Backend(35);
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(backend);
            HorizontalLayout bar = bar(ui, grid);

            click(ui, next(bar));
            assertEquals(IntStream.range(10, 20).boxed().toList(), shownIds(grid));
            assertEquals("Page 2, showing 10 results per page.", status(ui, bar));
            assertTrue(first(bar).isEnabled());
            assertTrue(previous(bar).isEnabled());

            click(ui, previous(bar));
            assertEquals(IntStream.range(0, 10).boxed().toList(), shownIds(grid));
            assertFalse(previous(bar).isEnabled());
        });
    }

    @Test
    void partialPageRevealsTheSize() {
        Backend backend = new Backend(35);
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(backend);
            HorizontalLayout bar = bar(ui, grid);

            click(ui, next(bar));
            click(ui, next(bar));
            click(ui, next(bar));

            assertEquals(IntStream.range(30, 35).boxed().toList(), shownIds(grid));
            // size is now known: page buttons instead of the status text
            assertEquals(List.of("1", "2", "3", "4"), pageButtons(ui, bar));
            assertEquals(null, status(ui, bar));
            assertFalse(next(bar).isEnabled());
            assertFalse(last(bar).isEnabled());
            assertFalse(pageButton(ui, bar, 4).isEnabled(), "current page button is disabled");
        });
    }

    @Test
    void emptyPageStaysOnThePreviousPage() {
        Backend backend = new Backend(20);
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(backend);
            HorizontalLayout bar = bar(ui, grid);

            click(ui, next(bar));
            click(ui, next(bar)); // past the end, backend returns nothing

            assertEquals(IntStream.range(10, 20).boxed().toList(), shownIds(grid));
            assertEquals(List.of("1", "2"), pageButtons(ui, bar));
            assertFalse(next(bar).isEnabled());
            assertFalse(pageButton(ui, bar, 2).isEnabled());
        });
    }

    @Test
    void totalResultsEnablesPageButtonsAndLast() {
        Backend backend = new Backend(95);
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(backend);
            grid.setTotalResults(95);
            HorizontalLayout bar = bar(ui, grid);

            // 10 pages or more: a window of 9 page buttons around the current page
            assertEquals(List.of("1", "2", "3", "4", "5", "6", "7", "8", "9"), pageButtons(ui, bar));
            assertTrue(last(bar).isEnabled());

            click(ui, last(bar));
            assertEquals(IntStream.range(90, 95).boxed().toList(), shownIds(grid));
            assertEquals(List.of("2", "3", "4", "5", "6", "7", "8", "9", "10"), pageButtons(ui, bar));
            assertFalse(next(bar).isEnabled());
            assertFalse(last(bar).isEnabled());
            assertFalse(pageButton(ui, bar, 10).isEnabled());

            click(ui, pageButton(ui, bar, 3));
            assertEquals(IntStream.range(20, 30).boxed().toList(), shownIds(grid));
            assertTrue(next(bar).isEnabled());
        });
    }

    @Test
    void manyPagesShowAWindowOfPageButtons() {
        Backend backend = new Backend(1000);
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(backend);
            grid.setTotalResults(1000);
            HorizontalLayout bar = bar(ui, grid);

            assertEquals(List.of("1", "2", "3", "4", "5", "6", "7", "8", "9"), pageButtons(ui, bar));

            click(ui, pageButton(ui, bar, 9));
            assertEquals(List.of("5", "6", "7", "8", "9", "10", "11", "12", "13"), pageButtons(ui, bar));

            click(ui, last(bar));
            assertEquals(List.of("92", "93", "94", "95", "96", "97", "98", "99", "100"),
                    pageButtons(ui, bar));
            assertEquals(IntStream.range(990, 1000).boxed().toList(), shownIds(grid));
        });
    }

    @Test
    void pageSizeChangeRefetches() {
        Backend backend = new Backend(35);
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(backend);
            grid.setPageSize(5);

            assertEquals(IntStream.range(0, 5).boxed().toList(), shownIds(grid));
            assertEquals("Page 1, showing 5 results per page.", status(ui, bar(ui, grid)));
        });
    }

    @Test
    void customStatusMessage() {
        Backend backend = new Backend(35);
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(backend);
            grid.setStatusMessage(new MessageFormat("Sivu {0}, {1} per sivu"));
            assertEquals("Sivu 1, 10 per sivu", status(ui, bar(ui, grid)));
        });
    }

    @Test
    void sortingRefetchesTheCurrentPage() {
        Backend backend = new Backend(35);
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(backend);
            click(ui, next(bar(ui, grid)));
            backend.requestedPages.clear();

            backend.order = Comparator.comparingInt(Item::id).reversed();
            grid.sort(GridSortOrder.desc(grid.getColumnByKey("id")).build());

            assertEquals(List.of(1L), backend.requestedPages);
            assertEquals(IntStream.range(0, 10).map(i -> 24 - i).boxed().toList(), shownIds(grid));
        });
    }

    @Test
    void newDataProviderResetsToFirstPageAndUnknownSize() {
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(new Backend(35));
            grid.setTotalResults(35);
            HorizontalLayout bar = bar(ui, grid);
            click(ui, pageButton(ui, bar, 3));

            grid.setPagingDataProvider(new Backend(200));

            bar = bar(ui, grid);
            assertEquals(IntStream.range(0, 10).boxed().toList(), shownIds(grid));
            assertEquals("Page 1, showing 10 results per page.", status(ui, bar));
            assertTrue(pageButtons(ui, bar).isEmpty());
            assertFalse(previous(bar).isEnabled());
            assertTrue(next(bar).isEnabled());
        });
    }

    @Test
    void bothModeKeepsBarsInSync() {
        Backend backend = new Backend(95);
        PagingGrid<Item> g = newGrid();
        g.setPaginationBarMode(PagingGrid.PaginationBarMode.BOTH);
        inUI(g, (ui, grid) -> {
            grid.setPagingDataProvider(backend);
            grid.setTotalResults(95);
            List<HorizontalLayout> bars = bars(ui, grid);
            assertEquals(2, bars.size());
            HorizontalLayout top = bars.get(0);
            HorizontalLayout bottom = bars.get(1);

            click(ui, next(top));
            assertEquals(IntStream.range(10, 20).boxed().toList(), shownIds(grid));
            assertFalse(pageButton(ui, bottom, 2).isEnabled());
            assertTrue(previous(bottom).isEnabled());

            click(ui, last(bottom));
            assertEquals(IntStream.range(90, 95).boxed().toList(), shownIds(grid));
            assertFalse(pageButton(ui, top, 10).isEnabled());
            assertFalse(next(top).isEnabled());
        });
    }

    @Test
    void bottomModeHasSingleBar() {
        PagingGrid<Item> g = newGrid();
        g.setPaginationBarMode(PagingGrid.PaginationBarMode.BOTTOM);
        inUI(g, (ui, grid) -> {
            grid.setPagingDataProvider(new Backend(35));
            HorizontalLayout bar = bar(ui, grid);
            click(ui, next(bar));
            assertEquals(IntStream.range(10, 20).boxed().toList(), shownIds(grid));
        });
    }

    @Test
    void bothModeCanBeSwitchedBackToSingleBar() {
        PagingGrid<Item> g = newGrid();
        g.setPaginationBarMode(PagingGrid.PaginationBarMode.BOTH);
        inUI(g, (ui, grid) -> {
            grid.setPagingDataProvider(new Backend(35));
            assertEquals(2, bars(ui, grid).size());
            grid.setPaginationBarMode(PagingGrid.PaginationBarMode.TOP);
            assertEquals(1, bars(ui, grid).size());
            assertTrue(grid.getPaginationBar().isAttached());
        });
    }

    // ---- fixed along the PaginationBar refactoring (#83) --------------------

    public record SingleColumn(int id) {
    }

    @Test
    void singleColumnGrid() {
        PagingGrid<SingleColumn> grid = new PagingGrid<>(SingleColumn.class);
        try (BrowserlessUIContext ui = BrowserlessUIContext.forComponent(() -> grid)) {
            grid.setPagingDataProvider((page, pageSize) -> IntStream.range(0, 35)
                    .skip(page * pageSize).limit(pageSize).mapToObj(SingleColumn::new).toList());
            ui.test(grid.getPaginationBar().getNextButton()).click();
            assertEquals(10, grid.getListDataView().getItems().findFirst().orElseThrow().id());
        }
    }

    @Test
    void pageSizeConstructorIsRespected() {
        PagingGrid<Item> grid = new PagingGrid<>(25);
        grid.addColumn(Item::id);
        grid.addColumn(Item::name);
        inUI(grid, (ui, g) -> {
            g.setPagingDataProvider(new Backend(100));
            assertEquals(25, g.getPageSize());
            assertEquals(25, shownIds(g).size());
        });
    }

    @Test
    void columnsAddedAfterDataProviderStillGetTheBar() {
        PagingGrid<Item> grid = new PagingGrid<>();
        grid.setPagingDataProvider(new Backend(35));
        grid.addColumn(Item::id);
        grid.addColumn(Item::name);
        inUI(grid, (ui, g) -> {
            click(ui, next(bar(ui, g)));
            assertEquals(IntStream.range(10, 20).boxed().toList(), shownIds(g));
        });
    }

    @Test
    void emptyDataAfterResetIsShownAsEmpty() {
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(new Backend(35));
            grid.setPagingDataProvider(new Backend(0));
            assertTrue(shownIds(grid).isEmpty());
        });
    }

    @Test
    void pageCountFollowsPageSize() {
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(new Backend(40));
            grid.setTotalResults(40);
            assertEquals(List.of("1", "2", "3", "4"), pageButtons(ui, bar(ui, grid)));
            grid.setPageSize(20);
            assertEquals(List.of("1", "2"), pageButtons(ui, bar(ui, grid)));
        });
    }

    // ---- the pagination bar API (#83) ----------------------------------------

    @Test
    void paginationBarExposesState() {
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(new Backend(95));
            PaginationBar<Item> bar = grid.getPaginationBar();
            List<Long> notified = new ArrayList<>();
            bar.addStateChangeListener(e -> notified.add(e.getCurrentPage()));

            bar.setCurrentPage(3);
            assertEquals(3, bar.getCurrentPage());
            assertEquals(IntStream.range(30, 40).boxed().toList(), shownIds(grid));
            assertEquals(List.of(3L), notified);
            assertEquals(null, bar.getPageCount());

            grid.setTotalResults(95);
            assertEquals(10L, bar.getPageCount());
        });
    }

    @Test
    void customComponentsCanBeAddedToTheBar() {
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(new Backend(35));
            List<Long> exported = new ArrayList<>();
            PaginationBar<Item> bar = grid.getPaginationBar();
            bar.add(new Button("Export page", e -> exported.add(bar.getCurrentPage())));

            click(ui, next(bar));
            click(ui, ui.find(Button.class).from(grid).withText("Export page").single());
            assertEquals(List.of(1L), exported);
        });
    }

    /** A bar customised by subclassing, e.g. to show page buttons differently. */
    static class BracketBar extends PaginationBar<Item> {
        @Override
        protected Component createPageButton(long page, boolean current) {
            return new Button(current ? "[" + (page + 1) + "]" : "" + (page + 1),
                    e -> setCurrentPage(page));
        }

        @Override
        protected String formatStatus(long page, int pageSize) {
            return "p" + (page + 1);
        }
    }

    @Test
    void customisedBarViaSetter() {
        inUI(newGrid(), (ui, grid) -> {
            grid.setPagingDataProvider(new Backend(35));
            click(ui, next(bar(ui, grid)));

            BracketBar custom = new BracketBar();
            grid.setPaginationBar(custom);

            assertEquals(custom, bar(ui, grid));
            assertEquals("p1", status(ui, custom), "a new bar starts from the first page");
            grid.setTotalResults(35);
            assertEquals(1, ui.find(Button.class).from(custom).withText("[1]").all().size());
            click(ui, ui.find(Button.class).from(custom).withText("3").single());
            assertEquals(IntStream.range(20, 30).boxed().toList(), shownIds(grid));
        });
    }

    @Test
    void customisedBarViaSubclass() {
        PagingGrid<Item> g = new PagingGrid<>(Item.class) {
            @Override
            protected PaginationBar<Item> createPaginationBar() {
                return new BracketBar();
            }
        };
        g.setPaginationBarMode(PagingGrid.PaginationBarMode.BOTH);
        inUI(g, (ui, grid) -> {
            grid.setPagingDataProvider(new Backend(35));
            assertTrue(grid.getPaginationBar() instanceof BracketBar);
            List<HorizontalLayout> bars = bars(ui, grid);
            assertEquals("p1", status(ui, bars.get(0)));
            // the default secondary bar mirrors the custom primary bar
            assertEquals("Page 1, showing 10 results per page.", status(ui, bars.get(1)));
        });
    }

    @Test
    void standaloneBarWithAnyComponent() {
        Backend backend = new Backend(25);
        Div list = new Div();
        PaginationBar<Item> bar = new PaginationBar<>(backend, items -> {
            list.removeAll();
            items.forEach(i -> list.add(new Span(i.name())));
        });
        bar.setPageSize(20);
        assertEquals(20, list.getChildren().count());

        bar.getNextButton().click();
        assertEquals(5, list.getChildren().count());
        assertEquals(25L, bar.getTotalResults());
        assertFalse(bar.getNextButton().isEnabled());
    }

    @Test
    void mirrorBarFollowsAndControlsThePrimary() {
        Div list = new Div();
        PaginationBar<Item> primary = new PaginationBar<>(new Backend(35),
                items -> list.getElement().setText(items.get(0).name()));
        PaginationBar<Item> mirror = new PaginationBar<>(primary);
        try (BrowserlessUIContext ui = BrowserlessUIContext.forComponent(() -> new Div(primary, list, mirror))) {
            click(ui, mirror.getNextButton());
            assertEquals(1, primary.getCurrentPage());
            assertEquals("Item 10", list.getText());
            assertEquals("Page 2, showing 10 results per page.", status(ui, mirror));

            primary.setCurrentPage(0);
            assertFalse(mirror.getPreviousButton().isEnabled());
            assertEquals("Page 1, showing 10 results per page.", status(ui, mirror));
        }
    }
}
