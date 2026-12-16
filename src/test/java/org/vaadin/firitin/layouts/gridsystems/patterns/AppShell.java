package org.vaadin.firitin.layouts.gridsystems.patterns;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.dom.Style;
import org.vaadin.firitin.components.cssgrid.Row;

/**
 * The frame of a full-page application: navigation down the side, a top bar
 * and a content area, e.g. for analytics tools, CMS backends and SaaS
 * applications.
 * <pre>
 * +-----+-------------+
 * |     | top bar     |
 * | nav +-------------+
 * |     | content     |
 * +-----+-------------+
 * </pre>
 * <p>
 * The shell fills its parent; give it a height, e.g. make it the full
 * height of the page. The navigation and the content scroll on their own, so
 * the top bar stays in place while the content scrolls.
 * </p>
 * <pre>{@code
 * AppShell shell = new AppShell();
 * shell.setNav(sideNav);
 * shell.setTopbar(new H1("Reports"));
 * shell.setContent(reportsView);
 * }</pre>
 */
public class AppShell extends RegionGrid<AppShell.Region> {

    /** The navigation width used unless another is set. */
    public static final String DEFAULT_NAV_WIDTH = "240px";

    /** The top bar height used unless another is set. */
    public static final String DEFAULT_TOPBAR_HEIGHT = "60px";

    /** The regions of the shell, in reading order. */
    public enum Region {
        NAV, TOPBAR, CONTENT
    }

    private String navWidth = DEFAULT_NAV_WIDTH;
    private String topbarHeight = DEFAULT_TOPBAR_HEIGHT;

    /**
     * Creates an empty shell that fills its parent.
     */
    public AppShell() {
        super(Region.class);
        setSizeFull();
        arrange(false);
    }

    /**
     * Sets the navigation, which spans the full height and scrolls on its
     * own if it is higher than the shell.
     *
     * @param nav the navigation, e.g. a SideNav
     */
    public void setNav(Component nav) {
        setRegion(Region.NAV, nav);
        scrollable(nav);
    }

    /**
     * @param topbar the top bar, e.g. a title and actions
     */
    public void setTopbar(Component topbar) {
        setRegion(Region.TOPBAR, topbar);
    }

    /**
     * Sets the content, which scrolls on its own if it is higher than the
     * space below the top bar.
     *
     * @param content the content
     */
    public void setContent(Component content) {
        setRegion(Region.CONTENT, content);
        scrollable(content);
    }

    /**
     * @param navWidth a CSS length, e.g. "240px"
     */
    public void setNavWidth(String navWidth) {
        this.navWidth = navWidth;
        arrange(false);
    }

    public String getNavWidth() {
        return navWidth;
    }

    /**
     * @param topbarHeight a CSS length, e.g. "60px", or "auto" to size by
     *                     the top bar's content
     */
    public void setTopbarHeight(String topbarHeight) {
        this.topbarHeight = topbarHeight;
        arrange(false);
    }

    public String getTopbarHeight() {
        return topbarHeight;
    }

    private static void scrollable(Component component) {
        if (component != null) {
            component.getStyle().setOverflow(Style.Overflow.AUTO);
            // a grid item is by default at least as high as its content,
            // which would make the whole shell grow instead of scrolling
            component.getStyle().setMinHeight("0");
        }
    }

    @Override
    protected void arrange(boolean stacked) {
        var nav = areaOf(Region.NAV);
        setTemplateColumns(navWidth, "minmax(0, 1fr)");
        // minmax(0, 1fr): the content row never grows past the shell's height
        setTemplateRows(topbarHeight, "minmax(0, 1fr)");
        setTemplateAreas(
                new Row(nav, areaOf(Region.TOPBAR)),
                new Row(nav, areaOf(Region.CONTENT)));
    }
}
