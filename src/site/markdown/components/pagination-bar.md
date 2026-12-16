## PaginationBar

`PaginationBar` is the paging UI of [PagingGrid](paging-grid.html) as a
standalone component. Use it to show any data page by page, for example a list
of cards, an image gallery or search results laid out in a `FlexLayout`.

The bar shows first/previous/next/last buttons. When the total amount of results
is known, it also shows numbered page buttons around the current page.
Otherwise it shows a status text such as "Page 3, showing 10 results per page.".

### Basic usage

Give the bar two callbacks:

* a `PageProvider` that fetches one page from the backend, given the page
  number (starting from 0) and the page size, and
* a page consumer that shows the fetched items.

```java
VerticalLayout cards = new VerticalLayout();

PaginationBar<Person> bar = new PaginationBar<>(
        (page, pageSize) -> service.findAll(page, pageSize),
        persons -> {
            cards.removeAll();
            persons.forEach(p -> cards.add(new PersonCard(p)));
        });
bar.setPageSize(12);

add(bar, cards);
```

The first page is fetched as soon as the provider is set. Setting a provider
again, e.g. after a filter change, returns to the first page.

### Paging state

The bar owns the paging state. Read and change it through the bar:

```java
bar.setCurrentPage(2);      // fetches and shows the third page
bar.getCurrentPage();
bar.setPageSize(24);        // fetches the current page again with the new size
bar.setTotalResults(service.count()); // optional, enables numbered page buttons
bar.getPageCount();         // null while the total is not known
bar.refresh();              // fetch the current page again, e.g. after sorting
```

The total amount of results is optional. Without it, the bar finds the end of
the data by itself. A page with fewer items than the page size is the last one.
If the next page is empty, the previous page stays visible.

To react to page changes, e.g. to keep the page number in the URL, add a
listener:

```java
bar.addStateChangeListener(e -> updateUrl(e.getCurrentPage()));
```

### A second bar below the content

For long pages it is handy to have the same controls below the content too. A
bar created with another bar as its argument mirrors it. It shows the state of
the primary bar, and navigating with it navigates the primary bar.

```java
add(bar, cards, new PaginationBar<>(bar));
```

### Customising

The bar is a `HorizontalLayout`, so components can be added to it:

```java
bar.add(new Button("Export page", e -> export(bar.getCurrentPage())));
```

The navigation buttons are available via `getFirstButton()`,
`getPreviousButton()`, `getNextButton()` and `getLastButton()`. The status text
is available via `getStatus()`. These are regular components, so you can
restyle them, change icons or add tooltips. The number of page buttons is set
with `setMaxPageButtons(int)` (default 9).

The status text can be changed with a `MessageFormat`. Parameter `{0}` is the
current page and `{1}` the page size:

```java
bar.setStatusMessage(new MessageFormat("Sivu {0}"));
```

To change how page buttons or the status text are built, override
`createPageButton` or `formatStatus`:

```java
public class CompactPaginationBar<T> extends PaginationBar<T> {

    @Override
    protected Component createPageButton(long page, boolean current) {
        Button button = new Button(String.valueOf(page + 1), e -> setCurrentPage(page));
        if (current) {
            button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        }
        return button;
    }

    @Override
    protected String formatStatus(long page, int pageSize) {
        return "#" + (page + 1);
    }
}
```

Such a bar can also be used in a `PagingGrid` with `setPaginationBar(..)`.
