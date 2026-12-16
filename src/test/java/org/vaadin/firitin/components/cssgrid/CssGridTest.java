package org.vaadin.firitin.components.cssgrid;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.dom.Style;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("deprecation")
class CssGridTest {

    @Test
    void getCellReturnsCellOfAddedComponent() {
        CssGrid grid = new CssGrid(3);
        Div chart = new Div();
        grid.add(chart).withColumnSpan(2).withRowSpan(2);

        // later change, e.g. from a value change listener
        grid.getCell(chart).withColumnSpan(3).withRowSpan(1);
        assertEquals("span 3", chart.getStyle().get("grid-column-end"));
        assertEquals("span 1", chart.getStyle().get("grid-row-end"));

        assertThrows(IllegalArgumentException.class, () -> grid.getCell(new Div()));
    }

    @Test
    void withColumnWritesSingleColumn() {
        CssGrid grid = new CssGrid(3);
        Div d = new Div();
        grid.add(d).withColumn(2).withRow(4);
        assertEquals("2", d.getStyle().get("grid-column-start"));
        assertNull(d.getStyle().get("grid-column-end"));
        assertEquals("4", d.getStyle().get("grid-row-start"));
    }

    @Test
    void positionAndSpanCombineInAnyOrder() {
        CssGrid grid = new CssGrid(6);
        Div a = new Div();
        Div b = new Div();
        grid.add(a).withColumn(2).withColumnSpan(3);
        grid.add(b).withColumnSpan(3).withColumn(2);
        for (Div d : List.of(a, b)) {
            assertEquals("2", d.getStyle().get("grid-column-start"));
            assertEquals("span 3", d.getStyle().get("grid-column-end"));
            assertNull(d.getStyle().get("grid-column"));
        }
    }

    @Test
    void movingReplacesPreviousPosition() {
        CssGrid grid = new CssGrid(3);
        Div figure = new Div();
        grid.add(figure).withFullWidth();
        assertEquals("1", grid.getCell(figure).getColumnStart());
        assertEquals("-1", grid.getCell(figure).getColumnEnd());

        grid.getCell(figure).withColumns(2, 3);
        assertEquals("2", figure.getStyle().get("grid-column-start"));
        assertEquals("3", figure.getStyle().get("grid-column-end"));

        grid.getCell(figure).withArea("main");
        assertNull(figure.getStyle().get("grid-column-start"));
        assertEquals("main", grid.getCell(figure).getArea());

        grid.getCell(figure).withColumns(1, 2);
        assertNull(figure.getStyle().get("grid-area"));
    }

    @Test
    void justifySelfWritesValidCss() {
        CssGrid grid = new CssGrid();
        Div a = new Div();
        Div b = new Div();
        grid.add(a).withJustifySelf(CssGrid.Justify.SELF_END);
        grid.add(b).withJustifySelf(Style.JustifyContent.FLEX_END);
        assertEquals("self-end", a.getStyle().get("justify-self"));
        assertEquals(CssGrid.Justify.SELF_END, grid.getCell(a).getJustifySelf());
        assertEquals("flex-end", b.getStyle().get("justify-self"));
    }

    @Test
    void containerSettersAndGetters() {
        CssGrid grid = new CssGrid();
        grid.setAutoFlow(CssGrid.AutoFlow.ROW_DENSE);
        assertEquals("row dense", grid.getStyle().get("grid-auto-flow"));
        assertEquals(CssGrid.AutoFlow.ROW_DENSE, grid.getAutoFlow());
        grid.setAutoFlow(null);
        assertNull(grid.getAutoFlow());

        grid.setAutoColumns("10rem");
        assertEquals("10rem", grid.getAutoColumns());
        grid.setJustifyItems(CssGrid.Justify.CENTER);
        assertEquals(CssGrid.Justify.CENTER, grid.getJustifyItems());
        grid.setAlignItems(Style.AlignItems.START);
        assertEquals("start", grid.getAlignItems());
        grid.setTemplateRows("auto", "1fr");
        assertEquals("auto 1fr", grid.getTemplateRows());
        grid.setRowGap("2px");
        assertEquals("2px", grid.getRowGap());
    }

    @Test
    void responsiveColumnsUseGap() {
        CssGrid grid = new CssGrid();
        grid.setGap("1rem");
        grid.setResponsiveColumns("240px", 3);
        assertEquals("repeat(auto-fill, minmax(max(min(100%, 240px), (100% - 2 * var(--viritin-cssgrid-column-gap, 0px)) / 3), 1fr))",
                grid.getTemplateColumns());
        assertEquals("1rem", grid.getStyle().get(CssGrid.COLUMN_GAP_PROPERTY));

        grid.setGap("1rem calc(2px + 1rem)");
        assertEquals("calc(2px + 1rem)", grid.getStyle().get(CssGrid.COLUMN_GAP_PROPERTY));
        grid.setColumnGap("3px");
        assertEquals("3px", grid.getColumnGap());
        assertEquals("3px", grid.getStyle().get(CssGrid.COLUMN_GAP_PROPERTY));

        grid.setResponsiveColumns("10rem");
        assertEquals("repeat(auto-fill, minmax(min(100%, 10rem), 1fr))", grid.getTemplateColumns());
    }
    @Test
    void namedLinesAndBreakout() {
        CssGrid article = new CssGrid();
        article.setBreakoutColumns("40rem", "1rem");
        assertTrue(article.hasClassName(CssGrid.BREAKOUT_CLASS));
        assertEquals("[full-start] minmax(0, 1fr) [content-start] min(40rem, 100% - 2 * 1rem) [content-end] minmax(0, 1fr) [full-end]",
                article.getTemplateColumns());

        Div figure = new Div();
        article.add(figure).withFullBleed();
        assertEquals("full-start", figure.getStyle().get("grid-column-start"));
        assertEquals("full-end", figure.getStyle().get("grid-column-end"));
        article.getCell(figure).withContentColumn();
        assertEquals("content-start", figure.getStyle().get("grid-column-start"));

        Div row = new Div();
        article.add(row).withRows("a", "b");
        assertEquals("a", row.getStyle().get("grid-row-start"));
        assertEquals("b", row.getStyle().get("grid-row-end"));

        // other templates don't have the named lines, so the default column must go
        article.setTemplateColumns("1fr");
        assertFalse(article.hasClassName(CssGrid.BREAKOUT_CLASS));
    }

    @Test
    void subgrid() {
        CssGrid list = new CssGrid();
        list.setTemplateColumns("max-content", "1fr");
        CssGrid card = new CssGrid();
        card.setSubgridColumns();
        card.setSubgridRows();
        list.add(card).withFullWidth().withRowSpan(3);
        assertEquals("subgrid", card.getTemplateColumns());
        assertEquals("subgrid", card.getTemplateRows());
    }

    @Test
    void addVarargsReturnsThroughCellLogic() {
        CssGrid grid = new CssGrid(2);
        Div a = new Div();
        Div b = new Div();
        grid.add(a, b);
        assertEquals(2, grid.getChildren().count());
        assertNotNull(grid.getCell(b));
    }

    @Test
    void lineAtPosition() {
        double[] tracks = {100, 100, 100};
        // gap 10: tracks at 0-100, 110-210, 220-320
        assertEquals(1, GridTracks.lineAt(-5, tracks, 10));
        assertEquals(1, GridTracks.lineAt(50, tracks, 10));
        assertEquals(1, GridTracks.lineAt(104, tracks, 10));
        assertEquals(2, GridTracks.lineAt(106, tracks, 10));
        assertEquals(2, GridTracks.lineAt(209, tracks, 10));
        assertEquals(3, GridTracks.lineAt(300, tracks, 10));
        assertEquals(3, GridTracks.lineAt(999, tracks, 10));
        assertEquals(1, GridTracks.lineAt(10, new double[0], 0));

        GridTracks g = new GridTracks(150, 30, tracks, new double[]{24, 24}, 10, 0);
        assertEquals(2, g.getColumn());
        assertEquals(2, g.getRow());
        assertEquals(1, g.getRowAt(30 - 20));
        // 32px rows, 2px gap: starts at 0, 34, 68, 102, 136
        double[] rows = {32, 32, 32, 32, 32};
        assertEquals(4, GridTracks.trackStartNearest(94, rows, 2));
        assertEquals(5, GridTracks.trackStartNearest(147, rows, 2));
        assertEquals(1, GridTracks.trackStartNearest(-40, rows, 2));
        assertEquals(5, GridTracks.trackStartNearest(900, rows, 2));
    }

    @Test
    void cellListenersRegisterAndUnregister() {
        CssGrid grid = new CssGrid(3);
        var r1 = grid.addCellDropListener(e -> {});
        var r2 = grid.addCellDropListener(e -> {});
        assertTrue(com.vaadin.flow.component.dnd.DropTarget.configure(grid).isActive());
        r1.remove();
        r1.remove(); // once
        assertTrue(com.vaadin.flow.component.dnd.DropTarget.configure(grid).isActive());
        r2.remove();
        assertFalse(com.vaadin.flow.component.dnd.DropTarget.configure(grid).isActive());

        var c = grid.addCellClickListener(e -> {});
        c.remove();
        grid.addCellClickListener(e -> {});
    }
}
