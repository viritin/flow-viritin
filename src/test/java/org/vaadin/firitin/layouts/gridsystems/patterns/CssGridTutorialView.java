package org.vaadin.firitin.layouts.gridsystems.patterns;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.dom.Style;
import com.vaadin.flow.router.Route;
import org.vaadin.firitin.components.cssgrid.CssGrid;
import org.vaadin.firitin.components.cssgrid.CssGrid.EmptyColumns;
import org.vaadin.firitin.util.ResizeObserver;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.stream.IntStream;

/**
 * The layouts of the
 * <a href="https://www.csspixels.com/blog/css-grid-tutorial">CSS Grid tutorial</a>
 * at csspixels.com, built in Java with {@link CssGrid} and the layout classes
 * of this package.
 */
@Route
@SuppressWarnings("deprecation")
public class CssGridTutorialView extends VerticalLayout {

    public CssGridTutorialView() {
        add(new H2("Your first grid: three columns of cards"));
        add(new CardGrid(cards(12)) {{
            setId("first-grid");
            setFixedColumns(3);
        }});

        add(new H2("Column templates and the fr unit"));
        add(new TrackExample("300px", "1fr", "1fr"));
        add(new TrackExample("1fr", "2fr"));
        add(new TrackExample("260px", "1fr"));
        add(new TrackExample("repeat(3, minmax(200px, 1fr))"));

        add(new H2("Gap: 32px between rows, 24px between columns"));
        add(new CssGrid(3) {{
            setWidthFull();
            setGap("32px 24px");
            add(cards(6));
        }});

        add(new H2("Keep or collapse empty columns (auto-fill vs auto-fit)"));
        add(new EmptyColumnsExample());

        add(new H2("Layout 1: responsive card grid"));
        add(new CardGrid(cards(7)) {{
            setId("card-grid");
            setMaxColumns(4);
        }});

        add(new H2("Layout 2: classic sidebar"));
        add(new SidebarExample());

        add(new H2("Layout 3: full-page dashboard (app shell)"));
        add(new AppShell() {{
            setId("app-shell");
            setHeight("320px");
            getStyle().setBorder("1px solid var(--vaadin-border-color, lightgray)");
            setNav(region("Navigation", 30));
            setTopbar(region("Top bar"));
            setContent(region("Content that scrolls on its own", 40));
        }});

        add(new H2("Layout 4: responsive image gallery"));
        add(new GalleryExample());

        add(new H2("Layout 5: holy grail"));
        add(new HolyGrailLayout() {{
            setId("holy-grail");
            setMinHeight("300px");
            setHeader(region("Header"));
            setStart(region("Left"));
            setMain(region("Main"));
            setEnd(region("Right"));
            setFooter(region("Footer"));
        }});

        add(new H2("Named template areas: dashboard"));
        add(new HolyGrailLayout() {{
            setId("dashboard");
            setMinHeight("300px");
            setStartWidth("260px");
            setEndWidth("300px");
            setHeader(region("Header"));
            setStart(region("Sidebar"));
            setMain(region("Main"));
            setEnd(region("Aside"));
            setFooter(region("Footer"));
        }});
    }

    /**
     * A row of labelled boxes showing how a column template divides the
     * width.
     */
    static class TrackExample extends VerticalLayout {
        TrackExample(String... columns) {
            setPadding(false);
            setSpacing(false);
            CssGrid grid = new CssGrid();
            grid.setWidthFull();
            grid.setTemplateColumns(columns);
            grid.setGap("24px");
            int count = grid.getTemplateColumns().startsWith("repeat(3") ? 3 : columns.length;
            for (int i = 0; i < count; i++) {
                grid.add(region(""));
            }
            add(new Span("grid-template-columns: " + grid.getTemplateColumns()), grid);
            // show the rendered widths once the browser has laid them out
            grid.getChildren().forEach(c -> c.getElement().executeJs("""
                    new ResizeObserver(() => this.textContent =
                        Math.round(this.getBoundingClientRect().width) + 'px').observe(this)"""));
        }
    }

    static class EmptyColumnsExample extends VerticalLayout {
        EmptyColumnsExample() {
            setPadding(false);
            CardGrid grid = new CardGrid(cards(3));
            grid.setId("empty-columns");
            grid.setMinimumCardWidth("200px");
            add(new RadioButtonGroup<EmptyColumns>() {{
                setItems(EmptyColumns.values());
                setItemLabelGenerator(e -> e == EmptyColumns.KEEP
                        ? "Keep (auto-fill): cards keep their size"
                        : "Collapse (auto-fit): cards stretch to fill the row");
                setValue(grid.getEmptyColumns());
                addValueChangeListener(e -> grid.setEmptyColumns(e.getValue()));
            }}, grid);
        }
    }

    static class SidebarExample extends VerticalLayout {
        SidebarExample() {
            setPadding(false);
            SidebarLayout layout = new SidebarLayout(region("Sidebar"), region("Content", 6));
            layout.setId("sidebar-layout");
            // shows that the server hears only of crossing the breakpoints, not every resize
            Span changes = new Span();
            changes.setId("breakpoint-changes");
            int[] count = {0};
            ResizeObserver.get().observeBreakpoints(layout, change -> changes.setText(
                    "Breakpoint changes: " + (++count[0]) + ", now " + change.width() + "px, "
                            + (change.isAtLeast(SidebarLayout.DEFAULT_STACK_BELOW) ? "side by side" : "stacked")),
                    SidebarLayout.DEFAULT_STACK_BELOW);
            add(new Checkbox("Sidebar on the end side", e -> layout.setSidebarSide(
                    e.getValue() ? SidebarLayout.Side.END : SidebarLayout.Side.START)), changes, layout);
        }
    }

    static class GalleryExample extends VerticalLayout {
        GalleryExample() {
            setPadding(false);
            ImageGallery gallery = new ImageGallery();
            gallery.setId("gallery");
            gallery.addImage(picture(0), "Featured picture").withColumnSpan(2).withRowSpan(2);
            for (int i = 1; i < 12; i++) {
                var cell = gallery.addImage(picture(i), "Picture " + i);
                if (i == 4) {
                    cell.withColumnSpan(2);
                }
            }
            add(new Checkbox("Fill holes", e -> gallery.setFillHoles(e.getValue())), gallery);
        }

        /** A generated placeholder picture, so the demo works offline. */
        private static String picture(int i) {
            String svg = """
                    <svg xmlns="http://www.w3.org/2000/svg" width="400" height="300">
                    <rect width="400" height="300" fill="hsl(%d, 60%%, 70%%)"/>
                    <text x="200" y="160" font-size="48" text-anchor="middle" font-family="sans-serif">%d</text>
                    </svg>""".formatted(i * 31 % 360, i);
            return "data:image/svg+xml," + URLEncoder.encode(svg, StandardCharsets.UTF_8).replace("+", "%20");
        }
    }

    private static Component[] cards(int count) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(i -> region("Card " + i))
                .toArray(Component[]::new);
    }

    private static Div region(String text) {
        return region(text, 1);
    }

    /**
     * A box with a background, standing in for real content.
     *
     * @param lines how many lines of text, to make it high
     */
    private static Div region(String text, int lines) {
        Div region = new Div(new H3(text));
        for (int i = 1; i < lines; i++) {
            region.add(new Paragraph("Line " + i));
        }
        region.addClassName("region");
        region.getStyle()
                .setBackground("var(--vaadin-background-container, #eef)")
                .setBorderRadius("var(--vaadin-radius-m, 6px)")
                .setPadding("var(--vaadin-padding-m, 0.75rem)")
                .setBoxSizing(Style.BoxSizing.BORDER_BOX);
        return region;
    }
}
