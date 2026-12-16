package org.vaadin.firitin.layouts.gridsystems.patterns;

import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.dom.Style;
import org.vaadin.firitin.components.cssgrid.CssGrid;

/**
 * A gallery of image tiles, e.g. a photo portfolio, product images or a
 * media library.
 * <p>
 * Tiles are {@value #DEFAULT_TILE_SIZE} high and at least as wide, with as
 * many in a row as fit. Images are cropped to fill their tile, so photos of
 * any aspect ratio line up. A featured image can span several tiles, and
 * {@link #setFillHoles(boolean)} lets smaller images fill the holes that
 * large ones leave.
 * </p>
 * <p>
 * Keep spans small, e.g. 2 by 2: an image that spans more columns than fit
 * on a narrow screen adds extra, narrow columns to the gallery.
 * </p>
 * <pre>{@code
 * ImageGallery gallery = new ImageGallery();
 * gallery.addImage("cover.jpg", "The new office").withColumnSpan(2).withRowSpan(2);
 * photos.forEach(p -> gallery.addImage(p.url(), p.caption()));
 * }</pre>
 */
@SuppressWarnings("deprecation")
public class ImageGallery extends CssGrid {

    /** The tile size used unless another is set. */
    public static final String DEFAULT_TILE_SIZE = "200px";

    /** The gap between tiles used unless another is set. */
    public static final String DEFAULT_GAP = "var(--vaadin-gap-s, 0.5rem)";

    private String tileSize;

    /**
     * Creates an empty gallery.
     */
    public ImageGallery() {
        setWidthFull();
        setGap(DEFAULT_GAP);
        setTileSize(DEFAULT_TILE_SIZE);
    }

    /**
     * Sets the height of a tile, which is also its minimum width. The tiles
     * share the width that is left in a row, so they are a bit wider than
     * high.
     *
     * @param tileSize a CSS length, e.g. "200px"
     */
    public void setTileSize(String tileSize) {
        this.tileSize = tileSize;
        setResponsiveColumns(tileSize, EmptyColumns.KEEP);
        setAutoRows(tileSize);
    }

    public String getTileSize() {
        return tileSize;
    }

    /**
     * Lets later images fill the holes left by images that span several
     * tiles. This changes the visual order of the images, but not the order
     * in which keyboard navigation and screen readers go through them.
     *
     * @param fillHoles true to fill holes
     */
    public void setFillHoles(boolean fillHoles) {
        setAutoFlow(fillHoles ? AutoFlow.ROW_DENSE : null);
    }

    public boolean isFillHoles() {
        return getAutoFlow() == AutoFlow.ROW_DENSE;
    }

    /**
     * Adds an image to the next free tile.
     *
     * @param src the image URL
     * @param alt the alternative text, describing the image for those who
     *            can not see it
     * @return the cell of the image, e.g. to make it span several tiles
     */
    public GridCell addImage(String src, String alt) {
        Image image = new Image(src, alt);
        image.setSizeFull();
        image.getStyle().setDisplay(Style.Display.BLOCK);
        // crop to fill the tile, Style has no typed setter for object-fit
        image.getStyle().set("object-fit", "cover");
        return add(image);
    }
}
