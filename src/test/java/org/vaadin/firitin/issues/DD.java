package org.vaadin.firitin.issues;

import com.vaadin.flow.component.dnd.DropTarget;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.util.Optional;

public class DD extends VerticalLayout {

    public DD() {
        add("Testing DD files");

        add(new DropTargetElem());
    }

    class DropTargetElem extends Div {
        public DropTargetElem() {

            DropTarget<DropTargetElem> dropTarget = DropTarget.create(this);

            dropTarget.addDropListener(event -> {


            });
        }
    }
}
