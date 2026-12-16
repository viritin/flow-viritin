package org.vaadin.firitin.layouts.gridsystems.patterns;

import com.vaadin.flow.component.Component;
import org.vaadin.firitin.components.cssgrid.Area;
import org.vaadin.firitin.components.cssgrid.Row;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The classic "holy grail" page: a header and a footer across the page, and
 * between them the main content with a column on either side, e.g. for
 * editorial sites, marketing pages and dashboards.
 * <pre>
 * +-------+--------+-----+
 * | header               |
 * +-------+--------+-----+
 * | start | main   | end |
 * +-------+--------+-----+
 * | footer               |
 * +-------+--------+-----+
 * </pre>
 * <p>
 * Every region is optional: a side column without a component takes no
 * space, so the same class also makes a page with one sidebar, or just a
 * header, content and footer. The main row takes the height that the header
 * and the footer leave, so with a minimum height, e.g.
 * {@code setMinHeight("100vh")}, the footer stays at the bottom of a short
 * page. When the layout is narrower than {@link #setStackBelow(int)} (by
 * default {@value #DEFAULT_STACK_BELOW} pixels), the regions are stacked in
 * reading order.
 * </p>
 * <pre>{@code
 * HolyGrailLayout page = new HolyGrailLayout();
 * page.setHeader(header);
 * page.setStart(navigation);
 * page.setMain(article);
 * page.setFooter(footer);
 * }</pre>
 */
public class HolyGrailLayout extends RegionGrid<HolyGrailLayout.Region> {

    /** The width of the side columns used unless another is set. */
    public static final String DEFAULT_SIDE_WIDTH = "180px";

    /** The layout width under which the regions are stacked. */
    public static final int DEFAULT_STACK_BELOW = 700;

    /** The regions of the layout, in reading order. */
    public enum Region {
        HEADER, START, MAIN, END, FOOTER
    }

    private String startWidth = DEFAULT_SIDE_WIDTH;
    private String endWidth = DEFAULT_SIDE_WIDTH;

    /**
     * Creates an empty layout.
     */
    public HolyGrailLayout() {
        super(Region.class);
        setGap("var(--vaadin-gap-m, 1rem)");
        setStackBelow(DEFAULT_STACK_BELOW);
    }

    public void setHeader(Component header) {
        setRegion(Region.HEADER, header);
    }

    /**
     * @param start the component before the main content, left in
     *              left-to-right languages, typically navigation
     */
    public void setStart(Component start) {
        setRegion(Region.START, start);
    }

    public void setMain(Component main) {
        setRegion(Region.MAIN, main);
    }

    /**
     * @param end the component after the main content, right in
     *            left-to-right languages, e.g. related links or ads
     */
    public void setEnd(Component end) {
        setRegion(Region.END, end);
    }

    public void setFooter(Component footer) {
        setRegion(Region.FOOTER, footer);
    }

    /**
     * @param startWidth a CSS length, e.g. "180px"
     */
    public void setStartWidth(String startWidth) {
        this.startWidth = startWidth;
        arrange(isStacked());
    }

    public String getStartWidth() {
        return startWidth;
    }

    /**
     * @param endWidth a CSS length, e.g. "180px"
     */
    public void setEndWidth(String endWidth) {
        this.endWidth = endWidth;
        arrange(isStacked());
    }

    public String getEndWidth() {
        return endWidth;
    }

    @Override
    protected void arrange(boolean stacked) {
        Area header = areaOf(Region.HEADER);
        Area main = areaOf(Region.MAIN);
        Area footer = areaOf(Region.FOOTER);
        if (stacked) {
            List<Row> rows = new ArrayList<>();
            List<String> heights = new ArrayList<>();
            for (Region r : Region.values()) {
                if (hasRegion(r)) {
                    rows.add(new Row(areaOf(r)));
                    heights.add(r == Region.MAIN ? "1fr" : "auto");
                }
            }
            setTemplateColumns("minmax(0, 1fr)");
            setTemplateRows(heights.toArray(String[]::new));
            setTemplateAreas(rows.toArray(Row[]::new));
            return;
        }
        // only the side columns that have a component take space
        List<String> columns = new ArrayList<>();
        List<Area> middle = new ArrayList<>();
        if (hasRegion(Region.START)) {
            columns.add(startWidth);
            middle.add(areaOf(Region.START));
        }
        columns.add("minmax(0, 1fr)");
        middle.add(main);
        if (hasRegion(Region.END)) {
            columns.add(endWidth);
            middle.add(areaOf(Region.END));
        }
        Area[] headerRow = new Area[columns.size()];
        Area[] footerRow = new Area[columns.size()];
        Arrays.fill(headerRow, header);
        Arrays.fill(footerRow, footer);
        setTemplateColumns(columns.toArray(String[]::new));
        setTemplateRows("auto", "1fr", "auto");
        setTemplateAreas(new Row(headerRow), new Row(middle.toArray(Area[]::new)), new Row(footerRow));
    }
}
