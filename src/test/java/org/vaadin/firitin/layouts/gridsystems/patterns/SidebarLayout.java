package org.vaadin.firitin.layouts.gridsystems.patterns;

import com.vaadin.flow.component.Component;
import org.vaadin.firitin.components.cssgrid.Row;

/**
 * A fixed width sidebar next to content that takes the rest of the width,
 * e.g. for documentation, admin panels and editors.
 * <p>
 * The sidebar can be on either side. When the layout is narrower than
 * {@link #setStackBelow(int)} (by default {@value #DEFAULT_STACK_BELOW}
 * pixels), the sidebar goes above the content.
 * </p>
 * <pre>{@code
 * SidebarLayout layout = new SidebarLayout(tableOfContents, article);
 * layout.setSidebarSide(SidebarLayout.Side.END);
 * }</pre>
 */
public class SidebarLayout extends RegionGrid<SidebarLayout.Region> {

    /** The sidebar width used unless another is set. */
    public static final String DEFAULT_SIDEBAR_WIDTH = "260px";

    /** The layout width under which the sidebar goes above the content. */
    public static final int DEFAULT_STACK_BELOW = 600;

    /** The regions of the layout, in reading order. */
    public enum Region {
        SIDEBAR, CONTENT
    }

    /** The side of the sidebar, in the direction of text. */
    public enum Side {
        /** Left in left-to-right languages. */
        START,
        /** Right in left-to-right languages. */
        END
    }

    private String sidebarWidth = DEFAULT_SIDEBAR_WIDTH;
    private Side side = Side.START;

    /**
     * Creates an empty sidebar layout.
     */
    public SidebarLayout() {
        super(Region.class);
        setGap("var(--vaadin-gap-m, 1rem)");
        setStackBelow(DEFAULT_STACK_BELOW);
    }

    /**
     * Creates a sidebar layout with the given components.
     *
     * @param sidebar the sidebar
     * @param content the content
     */
    public SidebarLayout(Component sidebar, Component content) {
        this();
        setSidebar(sidebar);
        setContent(content);
    }

    public void setSidebar(Component sidebar) {
        setRegion(Region.SIDEBAR, sidebar);
    }

    public void setContent(Component content) {
        setRegion(Region.CONTENT, content);
    }

    /**
     * @param sidebarWidth a CSS length, e.g. "260px" or "16rem"
     */
    public void setSidebarWidth(String sidebarWidth) {
        this.sidebarWidth = sidebarWidth;
        arrange(isStacked());
    }

    public String getSidebarWidth() {
        return sidebarWidth;
    }

    /**
     * Sets the side of the sidebar. The sidebar stays before the content
     * in reading order.
     *
     * @param side the side
     */
    public void setSidebarSide(Side side) {
        this.side = side;
        arrange(isStacked());
    }

    public Side getSidebarSide() {
        return side;
    }

    @Override
    protected void arrange(boolean stacked) {
        var sidebar = areaOf(Region.SIDEBAR);
        var content = areaOf(Region.CONTENT);
        if (stacked) {
            setTemplateColumns("minmax(0, 1fr)");
            setTemplateRows("auto", "1fr");
            setTemplateAreas(new Row(sidebar), new Row(content));
        } else if (side == Side.START) {
            setTemplateColumns(sidebarWidth, "minmax(0, 1fr)");
            setTemplateRows("1fr");
            setTemplateAreas(new Row(sidebar, content));
        } else {
            setTemplateColumns("minmax(0, 1fr)", sidebarWidth);
            setTemplateRows("1fr");
            setTemplateAreas(new Row(content, sidebar));
        }
    }
}
