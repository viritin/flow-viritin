package org.vaadin.firitin.components.cssgrid;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEvent;

import java.util.Optional;

/**
 * Fired when a {@link CssGrid} is clicked, with the grid cell under the
 * pointer. Also fired for clicks on empty cells.
 *
 * @see CssGrid#addCellClickListener(com.vaadin.flow.component.ComponentEventListener)
 */
@SuppressWarnings("deprecation")
public class CellClickEvent extends ComponentEvent<CssGrid> {

    private final GridTracks tracks;
    private final Component child;

    public CellClickEvent(CssGrid source, GridTracks tracks, Component child) {
        super(source, true);
        this.tracks = tracks;
        this.child = child;
    }

    /** @return the column (from 1) that was clicked */
    public int getColumn() {
        return tracks.getColumn();
    }

    /** @return the row (from 1) that was clicked */
    public int getRow() {
        return tracks.getRow();
    }

    /**
     * @return the child component of the grid that was clicked, empty if an
     * empty cell or a gap was clicked
     */
    public Optional<Component> getChild() {
        return Optional.ofNullable(child);
    }

    /** @return the rendered tracks and the pointer position */
    public GridTracks getTracks() {
        return tracks;
    }
}
