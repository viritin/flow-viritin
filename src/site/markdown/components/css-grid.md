## CssGrid

`CssGrid` is a layout built on
[CSS Grid](https://developer.mozilla.org/en-US/docs/Web/CSS/CSS_grid_layout/Basic_concepts_of_grid_layout),
with a typed Java API. Where `HorizontalLayout` and `VerticalLayout` arrange
components along one axis, a CSS grid places them in rows and columns at the
same time. One grid can replace a stack of nested layouts, and responsive
layouts need no server round trips or breakpoints: the browser computes the
layout.

> `CssGrid` is still marked `@Deprecated(forRemoval = false)`. This does not
> mean it is going away. It warns that the API may still change in backwards
> incompatible ways. Feedback is welcome, also when it "just works".
> `@SuppressWarnings("deprecation")` keeps your build quiet in the meantime.

### Basics

Define the columns, add components, and they flow into the next free cells
row by row:

```java
CssGrid grid = new CssGrid(3); // three equally wide columns
grid.setGap("1rem");
grid.add(new Span("A"), new Span("B"), new Span("C"), new Span("D"));
```

For other column widths, give a template in CSS syntax. The `fr` unit shares
the space that is left:

```java
grid.setTemplateColumns("260px", "1fr");          // fixed sidebar, flexible content
grid.setTemplateColumns("1fr", "2fr");            // one third and two thirds
grid.setTemplateColumns("repeat(4, minmax(0, 1fr))");
grid.setTemplateRows("auto", "1fr", "auto");
grid.setAutoRows("8rem");                         // height of rows created on demand
```

The gap can be set for both directions at once, or separately:
`setGap("2rem 1rem")` (row gap first), `setRowGap(..)`, `setColumnGap(..)`.

### Placing components

`add(component)` returns a `GridCell` that places and aligns that component.
Grid lines count from 1, like in CSS, and negative numbers count from the end:

```java
grid.add(header).withFullWidth();                 // from the first to the last line
grid.add(chart).withColumnSpan(2).withRowSpan(2); // the browser finds the place
grid.add(badge).withColumn(3).withRow(1)
        .withJustifySelf(CssGrid.Justify.END)
        .withAlignSelf(Style.AlignSelf.START);
grid.add(footer).withColumns(1, -1);              // same as withFullWidth()
```

Position and span combine in any order, e.g. `withColumn(2).withColumnSpan(3)`.
To move or resize a component later, e.g. in a listener, get its cell again:

```java
grid.getCell(chart).withColumnSpan(3);
```

### Responsive columns without breakpoints

`setResponsiveColumns` creates as many columns as fit, each at least the given
width. The columns share the width that is left. When the layout gets
narrower, cards wrap to new rows. This happens entirely in the browser:

```java
CssGrid cards = new CssGrid();
cards.setGap("1rem");
cards.setResponsiveColumns("16rem");    // as many as fit
cards.setResponsiveColumns("16rem", 4); // ... but at most four
```

What happens when there are fewer cards than would fit in a row:

* `EmptyColumns.KEEP` (default, CSS `auto-fill`) keeps the empty columns, so
  every card has the same width however many there are. Good for galleries and
  lists that grow over time.
* `EmptyColumns.COLLAPSE` (CSS `auto-fit`) lets the cards stretch to fill the
  row. Good for a handful of cards that should use the whole width.

```java
cards.setResponsiveColumns("16rem", CssGrid.EmptyColumns.COLLAPSE);
```

### Dense packing

Large components can leave holes that later, smaller ones could fill. With
dense packing the browser fills them. This makes a dashboard or a gallery of
mixed sizes look tidy:

```java
CssGrid dashboard = new CssGrid(4);
dashboard.setGap("1rem");
dashboard.setAutoRows("10rem");
dashboard.setAutoFlow(CssGrid.AutoFlow.ROW_DENSE);
dashboard.add(salesChart).withColumnSpan(2).withRowSpan(2);
dashboard.add(map).withColumnSpan(3);
dashboard.add(visitors, orders, conversion, returns);
```

Dense packing changes only the visual order. Screen readers and keyboard
navigation still follow the order in which the components were added.

### Named template areas

Areas describe a layout like a map. Define each area once, draw the rows, and
assign components to areas:

```java
Area header = new Area("header");
Area nav = new Area("nav");
Area main = new Area("main");
Area footer = new Area("footer");

CssGrid page = new CssGrid();
page.setTemplateColumns("220px", "1fr");
page.setTemplateRows("auto", "1fr", "auto");
page.setTemplateAreas(
        new Row(header, header),
        new Row(nav, main),
        new Row(footer, footer));

page.add(new H1("My app")).withArea(header);
page.add(menu).withArea(nav);
page.add(content).withArea(main);
page.add(new Span("© 2026")).withArea(footer);
```

To switch to a different arrangement, e.g. a single column on phones, call
`setTemplateAreas` again with other rows. The components and their areas stay
as they are. `ResizeObserver.get().observeBreakpoints(..)` tells the server
when the width crosses a limit, without traffic on every resize.

### Article with breakout images

`setBreakoutColumns` sets up the typical article layout. Text stays in a
readable middle column, and selected components span the full width:

```java
CssGrid article = new CssGrid();
article.setBreakoutColumns("40rem", "1rem"); // max text width, minimum side margin
article.setRowGap("1rem");
article.add(new H1("Title"), new Paragraph(intro));
article.add(heroImage).withFullBleed();
article.add(new Paragraph(body));
```

Components without explicit placement go to the middle column. The named lines
`full-start`, `content-start`, `content-end` and `full-end` can also be used
directly with `withColumns("content-start", "full-end")`.

### Subgrid: line up content across cards

With a subgrid, a nested grid uses the tracks of its parent. Labels and values
in separate cards then line up as if they were in one table:

```java
CssGrid orders = new CssGrid();
orders.setTemplateColumns("max-content", "1fr");
orders.setGap("0.75rem");

for (Order o : orderList) {
    CssGrid card = new CssGrid();
    card.setSubgridColumns();
    card.add(new H4("Order " + o.getNumber())).withFullWidth();
    card.add(new Span("Customer"), new Span(o.getCustomer()));
    card.add(new Span("Shipping address"), new Span(o.getAddress()));
    orders.add(card).withFullWidth();
}
```

The label column is as wide as the longest label in *any* card.

### Example: a week planner in 30 lines

`addCellClickListener` tells which column and row was clicked, also when the
cell is empty. `addCellDropListener` tells where something was dropped.
Together with `getCell(..)` they make an interactive planner. You click an
empty slot to book a meeting and drag a meeting to move it. No add-on or
JavaScript is needed:

```java
public class WeekPlanner extends CssGrid {

    public WeekPlanner() {
        setTemplateColumns("4rem", "repeat(5, minmax(0, 1fr))");
        setTemplateRows("2rem", "repeat(10, 3rem)");
        setGap("2px");

        List<String> days = List.of("Mon", "Tue", "Wed", "Thu", "Fri");
        for (int d = 0; d < days.size(); d++) {
            add(new Span(days.get(d))).withColumn(d + 2).withRow(1);
        }
        for (int h = 0; h < 10; h++) {
            add(new Span((8 + h) + ":00")).withColumn(1).withRow(h + 2);
        }

        // Click an empty slot to book a two hour meeting
        addCellClickListener(e -> {
            if (e.getChild().isEmpty() && e.getColumn() > 1 && e.getRow() > 1) {
                Div meeting = new Div("Meeting");
                meeting.getStyle().setBackground("var(--vaadin-background-container-strong)");
                DragSource.configure(meeting, true);
                add(meeting).withColumn(e.getColumn()).withRow(e.getRow()).withRowSpan(2);
            }
        });

        // Drag a meeting to move it. The start cell takes into account where
        // the meeting was grabbed, so a meeting grabbed from its bottom half
        // does not jump down.
        addCellDropListener(e -> e.getDragSourceComponent().ifPresent(meeting ->
                getCell(meeting)
                        .withColumn(Math.max(2, e.getStartColumn()))
                        .withRow(Math.max(2, e.getStartRow()))));
    }
}
```

The same pattern fits seating plans, board games, Kanban-style boards with
fixed slots and room booking. It works anywhere the position in the grid *is*
the data.

### More examples

The test sources of Flow Viritin contain runnable views:

* `CssGridTutorialView` has the layouts of a popular CSS Grid tutorial: card
  grids, sidebar, app shell, image gallery and holy grail.
* `CssGridFeaturesView` has the breakout article, the subgrid cards and the
  week planner.
