package org.vaadin.firitin.components.cssgrid;

import tools.jackson.databind.JsonNode;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * The rendered track sizes of a {@link CssGrid} and a pointer position, as
 * reported by the browser with a click or a drop. Converts pixel positions to
 * grid lines on the server.
 * <p>
 * The positions are relative to the content box of the grid, in pixels, and
 * in RTL grids measured from the right edge, so column 1 is always the first
 * column. Tracks are assumed to start at the start edge, so a
 * {@code justify-content} or {@code align-content} other than the default
 * gives slightly off results.
 * </p>
 */
public final class GridTracks implements Serializable {

    /**
     * Collects the geometry in the browser. Evaluated with {@code event} and
     * {@code element} (the grid) in scope.
     */
    static final String JS = """
            (function() {
              const s = getComputedStyle(element);
              const r = element.getBoundingClientRect();
              const px = v => parseFloat(v) || 0;
              const tracks = v => (v || '').split(/\\s+/).filter(t => /px$/.test(t)).map(px);
              const rtl = s.direction === 'rtl';
              const width = element.clientWidth - px(s.paddingLeft) - px(s.paddingRight);
              let x = event.clientX - r.left - px(s.borderLeftWidth) - px(s.paddingLeft) + element.scrollLeft;
              if (rtl) { x = width - x; }
              return {
                x: x,
                y: event.clientY - r.top - px(s.borderTopWidth) - px(s.paddingTop) + element.scrollTop,
                columns: tracks(s.gridTemplateColumns),
                rows: tracks(s.gridTemplateRows),
                columnGap: px(s.columnGap),
                rowGap: px(s.rowGap)
              };
            })()""";

    private final double x;
    private final double y;
    private final double[] columns;
    private final double[] rows;
    private final double columnGap;
    private final double rowGap;

    GridTracks(double x, double y, double[] columns, double[] rows, double columnGap, double rowGap) {
        this.x = x;
        this.y = y;
        this.columns = columns;
        this.rows = rows;
        this.columnGap = columnGap;
        this.rowGap = rowGap;
    }

    static GridTracks of(JsonNode json) {
        return new GridTracks(
                json.path("x").asDouble(),
                json.path("y").asDouble(),
                toArray(json.path("columns")),
                toArray(json.path("rows")),
                json.path("columnGap").asDouble(),
                json.path("rowGap").asDouble());
    }

    private static double[] toArray(JsonNode array) {
        List<Double> values = new ArrayList<>();
        array.forEach(n -> values.add(n.asDouble()));
        return values.stream().mapToDouble(Double::doubleValue).toArray();
    }

    /**
     * Returns the track (counted from 1) that contains the given position. A
     * position in a gap belongs to the nearer track, a position before the
     * first track to the first and one after the last track to the last.
     */
    static int lineAt(double position, double[] tracks, double gap) {
        double start = 0;
        for (int i = 0; i < tracks.length; i++) {
            double end = start + tracks[i];
            if (position < end + gap / 2) {
                return i + 1;
            }
            start = end + gap;
        }
        return Math.max(1, tracks.length);
    }

    /**
     * Returns the track (counted from 1) whose start is nearest to the given
     * position. Used to snap the start edge of a dragged component.
     */
    static int trackStartNearest(double position, double[] tracks, double gap) {
        int best = 1;
        double bestDistance = Double.MAX_VALUE;
        double start = 0;
        for (int i = 0; i < tracks.length; i++) {
            double distance = Math.abs(position - start);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i + 1;
            }
            start += tracks[i] + gap;
        }
        return best;
    }

    /**
     * @param x a position from the start edge of the content box, in pixels
     * @return the column (from 1) whose start is nearest to the position
     */
    public int getColumnStartingNearest(double x) {
        return trackStartNearest(x, columns, columnGap);
    }

    /**
     * @param y a position from the top of the content box, in pixels
     * @return the row (from 1) whose start is nearest to the position
     */
    public int getRowStartingNearest(double y) {
        return trackStartNearest(y, rows, rowGap);
    }

    /** @return the pointer position from the start edge of the content box, in pixels */
    public double getX() {
        return x;
    }

    /** @return the pointer position from the top of the content box, in pixels */
    public double getY() {
        return y;
    }

    /** @return the number of rendered columns, implicit columns included */
    public int getColumnCount() {
        return columns.length;
    }

    /** @return the number of rendered rows, implicit rows included */
    public int getRowCount() {
        return rows.length;
    }

    /**
     * @return the column (from 1) under the pointer
     */
    public int getColumn() {
        return getColumnAt(x);
    }

    /**
     * @return the row (from 1) under the pointer
     */
    public int getRow() {
        return getRowAt(y);
    }

    /**
     * @param x a position from the start edge of the content box, in pixels
     * @return the column (from 1) at the given position
     */
    public int getColumnAt(double x) {
        return lineAt(x, columns, columnGap);
    }

    /**
     * @param y a position from the top of the content box, in pixels
     * @return the row (from 1) at the given position
     */
    public int getRowAt(double y) {
        return lineAt(y, rows, rowGap);
    }
}
