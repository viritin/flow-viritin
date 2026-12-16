package org.vaadin.firitin.components.cssgrid;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.dnd.DragSource;

import java.util.Optional;

/**
 * Fired when something is dropped on a {@link CssGrid}, with the grid cell
 * under the pointer. Works with components made draggable with
 * {@link DragSource}.
 *
 * @see CssGrid#addCellDropListener(com.vaadin.flow.component.ComponentEventListener)
 */
@SuppressWarnings("deprecation")
public class CellDropEvent extends ComponentEvent<CssGrid> {

    // keys used by Flow's DragSource to store the data on the drag source
    private static final String DRAG_DATA = "drag-source-data";
    private static final String START_OFFSET_X = "drag-start-offset-x";
    private static final String START_OFFSET_Y = "drag-start-offset-y";

    private final GridTracks tracks;
    private final Component dragSource;

    public CellDropEvent(CssGrid source, GridTracks tracks, Component dragSource) {
        super(source, true);
        this.tracks = tracks;
        this.dragSource = dragSource;
    }

    /** @return the column (from 1) under the pointer */
    public int getColumn() {
        return tracks.getColumn();
    }

    /** @return the row (from 1) under the pointer */
    public int getRow() {
        return tracks.getRow();
    }

    /**
     * The column where the start edge of the dragged component lands, when
     * it keeps the spot where it was grabbed, snapped to the nearest column.
     * E.g. a calendar entry grabbed from its middle should not move so that
     * its start is under the pointer.
     *
     * @return the column (from 1) for the start of the dragged component
     */
    public int getStartColumn() {
        return tracks.getColumnStartingNearest(tracks.getX() - getDragStartOffsetX());
    }

    /**
     * The row where the top edge of the dragged component lands, when it
     * keeps the spot where it was grabbed.
     *
     * @return the row (from 1) for the top of the dragged component
     * @see #getStartColumn()
     */
    public int getStartRow() {
        return tracks.getRowStartingNearest(tracks.getY() - getDragStartOffsetY());
    }

    /**
     * @return the dragged component, if the drag started from a server side
     * {@link DragSource} in the same UI
     */
    public Optional<Component> getDragSourceComponent() {
        return Optional.ofNullable(dragSource);
    }

    /**
     * @return the drag data set with {@link DragSource#setDragData(Object)}
     */
    public Optional<Object> getDragData() {
        return getDragSourceComponent().map(c -> ComponentUtil.getData(c, DRAG_DATA));
    }

    /** @return where the dragged component was grabbed, from its left edge, in pixels */
    public int getDragStartOffsetX() {
        return offset(START_OFFSET_X);
    }

    /** @return where the dragged component was grabbed, from its top edge, in pixels */
    public int getDragStartOffsetY() {
        return offset(START_OFFSET_Y);
    }

    private int offset(String key) {
        return getDragSourceComponent()
                .map(c -> ComponentUtil.getData(c, key))
                .filter(Number.class::isInstance)
                .map(n -> ((Number) n).intValue())
                .orElse(0);
    }

    /** @return the rendered tracks and the pointer position */
    public GridTracks getTracks() {
        return tracks;
    }
}
