## PagingGrid

`PagingGrid` is a Grid with "traditional" paging: the rows of one page are shown,
and a pagination bar with first/previous/next/last and numbered page buttons
moves between pages. Vaadin Grid normally loads rows lazily while the user
scrolls. That works well for most UIs, but sometimes pages are the better fit:

* Users talk about "the third page" or want to jump to the last one.
* The backend API is page based anyway, e.g. Spring Data `Pageable` or a REST
  API with `page` and `size` parameters.
* Counting all results is expensive or impossible. `PagingGrid` works without
  knowing the total amount of results.

The grid shows all rows of the page (`setAllRowsVisible(true)`), so it is sized
by its content instead of scrolling inside a fixed height.

### Basic usage

Give the grid a `PagingDataProvider`: a callback that returns one page, given
the page number (starting from 0) and the page size.

```java
PagingGrid<Person> grid = new PagingGrid<>(Person.class);
grid.setPageSize(20); // default is 10
grid.setPagingDataProvider((page, pageSize) ->
        repository.findAll(PageRequest.of((int) page, pageSize)).getContent());
add(grid);
```

Setting a data provider again, e.g. after the user changes a filter, resets
the grid to the first page.

### Total amount of results is optional

If the total amount of results is not known, the bar shows a status text
("Page 3, showing 20 results per page.") instead of numbered page buttons. The
grid finds the end of the data by itself: a page with fewer rows than the page
size is the last one, and if the next page is empty, the previous page stays
visible. From then on the size is known and page buttons are shown.

If you know the size, or a slower background count finds it later, tell the
grid:

```java
grid.setTotalResults(repository.count());
```

The status text can be changed, for example to translate it. Parameter `{0}` is
the current page and `{1}` the page size:

```java
grid.setStatusMessage(new MessageFormat("Sivu {0}, {1} tulosta sivulla"));
```

### Sorting

When the user sorts a column, the current page is fetched again. Read the sort
order from the grid in your data provider:

```java
grid.setPagingDataProvider((page, pageSize) -> {
    Sort sort = Sort.by("id");
    if (!grid.getSortOrder().isEmpty()) {
        GridSortOrder<Person> order = grid.getSortOrder().get(0);
        sort = Sort.by(order.getDirection() == SortDirection.ASCENDING
                ? Sort.Direction.ASC : Sort.Direction.DESC,
                order.getSorted().getKey());
    }
    return repository.findAll(PageRequest.of((int) page, pageSize, sort)).getContent();
});
```

### Where the bar is shown

By default the pagination bar is above the rows. It can also be placed below
them, or in both places. With `BOTH`, the two bars stay in sync.

```java
grid.setPaginationBarMode(PagingGrid.PaginationBarMode.BOTH);
```

### Customising the pagination bar

The bar is a [PaginationBar](pagination-bar.html), available via
`getPaginationBar()`. It also holds the paging state, so it is the place to
read or change the current page:

```java
long page = grid.getPaginationBar().getCurrentPage();
grid.getPaginationBar().setCurrentPage(0);
```

The bar is a `HorizontalLayout`, so extra actions can be added to it directly:

```java
PaginationBar<Person> bar = grid.getPaginationBar();
bar.addComponentAtIndex(2, new Button(VaadinIcon.DOWNLOAD.create(),
        e -> export(bar.getCurrentPage())));
```

For bigger changes, subclass `PaginationBar` (see
[its page](pagination-bar.html)) and give the grid an instance:

```java
grid.setPaginationBar(new MyPaginationBar());
```

or override the factory method in a `PagingGrid` subclass:

```java
public class PersonGrid extends PagingGrid<Person> {
    @Override
    protected PaginationBar<Person> createPaginationBar() {
        return new MyPaginationBar();
    }
}
```

In `BOTH` mode, the bar below the rows mirrors the main bar. Override
`createSecondaryPaginationBar(primary)` to customise it as well.
