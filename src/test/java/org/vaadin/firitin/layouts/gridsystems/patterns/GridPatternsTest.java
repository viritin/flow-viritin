package org.vaadin.firitin.layouts.gridsystems.patterns;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import org.junit.jupiter.api.Test;
import org.vaadin.firitin.components.cssgrid.CssGrid.EmptyColumns;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GridPatternsTest {

    @Test
    void cardGridModes() {
        CardGrid grid = new CardGrid();
        assertEquals("repeat(auto-fill, minmax(min(100%, 280px), 1fr))", grid.getTemplateColumns());
        grid.setEmptyColumns(EmptyColumns.COLLAPSE);
        assertTrue(grid.getTemplateColumns().startsWith("repeat(auto-fit,"));
        grid.setMaxColumns(4);
        assertTrue(grid.getTemplateColumns().contains("/ 4)"));
        grid.setFixedColumns(3);
        assertEquals("repeat(3, 1fr)", grid.getTemplateColumns());
        grid.setFixedColumns(0);
        assertTrue(grid.getTemplateColumns().startsWith("repeat(auto-fit,"));
    }

    @Test
    void holyGrailKeepsReadingOrderAndSkipsEmptySides() {
        HolyGrailLayout page = new HolyGrailLayout();
        page.setStackBelow(0);
        Div footer = new Div(), main = new Div(), header = new Div(), end = new Div();
        page.setFooter(footer);
        page.setMain(main);
        page.setHeader(header);
        // set in "wrong" order, DOM follows the regions
        assertEquals(List.of(header, main, footer), page.getChildren().toList());
        assertEquals("minmax(0, 1fr)", page.getTemplateColumns());
        assertEquals("\"header\" \"main\" \"footer\"", page.getTemplateAreas());

        page.setEnd(end);
        assertEquals(List.<Component>of(header, main, end, footer), page.getChildren().toList());
        assertEquals("minmax(0, 1fr) 180px", page.getTemplateColumns());
        assertEquals("\"header header\" \"main end\" \"footer footer\"", page.getTemplateAreas());

        Div newMain = new Div();
        page.setMain(newMain);
        assertEquals(List.<Component>of(header, newMain, end, footer), page.getChildren().toList());
        page.setEnd(null);
        assertEquals("minmax(0, 1fr)", page.getTemplateColumns());
    }

    @Test
    void stackedUntilWidthIsKnown() {
        // without a browser the width is unknown: narrow layout first
        SidebarLayout layout = new SidebarLayout(new Div(), new Div());
        assertTrue(layout.isStacked());
        assertEquals("\"sidebar\" \"content\"", layout.getTemplateAreas());

        layout.setStackBelow(0);
        assertFalse(layout.isStacked());
        assertEquals("\"sidebar content\"", layout.getTemplateAreas());
        layout.setSidebarSide(SidebarLayout.Side.END);
        assertEquals("\"content sidebar\"", layout.getTemplateAreas());
        assertEquals("minmax(0, 1fr) 260px", layout.getTemplateColumns());
    }

    @Test
    void appShellScrollsNavAndContent() {
        AppShell shell = new AppShell();
        Div nav = new Div(), content = new Div();
        shell.setNav(nav);
        shell.setContent(content);
        assertEquals("auto", content.getStyle().get("overflow"));
        assertEquals("0", nav.getStyle().get("min-height"));
        assertEquals("\"nav topbar\" \"nav content\"", shell.getTemplateAreas());
        assertEquals("60px minmax(0, 1fr)", shell.getTemplateRows());
    }
}
