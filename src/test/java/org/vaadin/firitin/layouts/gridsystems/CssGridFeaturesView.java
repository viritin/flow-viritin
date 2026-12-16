package org.vaadin.firitin.layouts.gridsystems;

import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dnd.DragSource;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import org.vaadin.firitin.components.cssgrid.CssGrid;

import java.util.ArrayList;
import java.util.List;

/**
 * Demonstrates breakout columns (named lines), subgrid and cell click/drop
 * events of {@link CssGrid}.
 */
@Route
@SuppressWarnings("deprecation")
public class CssGridFeaturesView extends VerticalLayout {

    public CssGridFeaturesView() {
        add(new H2("Breakout article"), new Article());
        add(new H2("Subgrid cards"), new AlignedCards());
        add(new H2("Week planner: click an empty cell to add, drag to move"), new Planner());
    }

    static class Article extends VerticalLayout {
        private final List<Div> figures = new ArrayList<>();
        private final CssGrid article = new CssGrid();

        Article() {
            setPadding(false);
            article.setId("article");
            article.setWidthFull();
            article.setBreakoutColumns("30rem", "1rem");
            article.setRowGap("1rem");
            article.add(new Paragraph("Text stays in a readable middle column. "
                    + "Paragraphs need no placement, they go to the content column by default."));
            figure();
            article.add(new Paragraph("Another paragraph after the figure."));
            figure();

            add(new Checkbox("Figures break out", true, e -> figures.forEach(f -> {
                if (e.getValue()) {
                    article.getCell(f).withFullBleed();
                } else {
                    article.getCell(f).withContentColumn();
                }
            })), article);
        }

        private void figure() {
            Div figure = new Div("Figure");
            figure.addClassName("figure");
            figure.getStyle().setBackground("lightsteelblue").setHeight("120px");
            article.add(figure).withFullBleed();
            figures.add(figure);
        }
    }

    static class AlignedCards extends CssGrid {
        AlignedCards() {
            setId("cards");
            setTemplateColumns("max-content", "1fr");
            setGap("0.75rem");
            card("Order 1042", "Customer", "Ada", "Shipping address", "Harbour street 1");
            card("Order 1043", "Customer", "Bo", "Note", "Leave at door");
        }

        private void card(String title, String... labelsAndValues) {
            CssGrid card = new CssGrid();
            card.addClassName("card");
            card.setSubgridColumns();
            card.setColumnGap("1.5rem");
            card.getStyle().setBorder("1px solid lightgray").setPadding("0.5rem");
            card.add(new Span(title)).withFullWidth();
            for (String s : labelsAndValues) {
                card.add(new Span(s));
            }
            add(card).withFullWidth();
        }
    }

    static class Planner extends CssGrid {
        private int counter;

        Planner() {
            setId("planner");
            setWidthFull();
            setTemplateColumns("4rem", "repeat(5, minmax(0, 1fr))");
            setTemplateRows("repeat(8, 2rem)");
            setGap("2px");
            getStyle().setBackground("whitesmoke");
            for (int i = 0; i < 5; i++) {
                add(new Span("Day " + (i + 1))).withColumn(i + 2).withRow(1);
            }
            for (int r = 2; r <= 8; r++) {
                add(new Span((7 + r) + ":00")).withColumn(1).withRow(r);
            }
            addCellClickListener(e -> {
                if (e.getChild().isEmpty() && e.getColumn() > 1 && e.getRow() > 1) {
                    entry(e.getColumn(), e.getRow());
                }
            });
            addCellDropListener(e -> e.getDragSourceComponent().ifPresent(c -> {
                int column = Math.max(2, e.getStartColumn());
                int row = Math.max(2, e.getStartRow());
                getCell(c).withColumn(column).withRow(row);
            }));
        }

        private void entry(int column, int row) {
            Div entry = new Div("Meeting " + (++counter));
            entry.addClassName("entry");
            entry.getStyle().setBackground("lightgreen").setOverflow(com.vaadin.flow.dom.Style.Overflow.HIDDEN);
            add(entry).withColumn(column).withRow(row).withRowSpan(2);
            DragSource.configure(entry, true);
        }
    }
}
