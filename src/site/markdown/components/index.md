## Components

Flow Viritin provides enhanced versions of many Vaadin core components as well as
entirely new UI building blocks.

### Fluent API wrappers

Most Vaadin core components have a "V"-prefixed wrapper that returns the
component itself from setter-like methods (named `with*` instead of `set*`).
This allows configuring components inline, for example in field declarations,
without introducing extra variables.

### VGrid

An enhanced Grid with sensible defaults, records support, an advanced
styling API and a grid-wide `CellFormatter`. Columns can be defined
with getter method references, like
`setColumns(Person::getFirstName, Person::getLastName)`, instead of
property name strings. See the dedicated
[VGrid page](vgrid.html) for details and examples.

### SearchSelect

A searchable single select built on the `vaadin-combo-box` web component, with
a server side written to avoid unnecessary round trips. Lists of up to 1000
items are filtered entirely in the browser. Larger lists and backend queries
hit the server only when the user pauses typing. See the
[SearchSelect page](search-select.html).

### Uploads & Downloads

* **UploadFileHandler** -- Upload component with a straightforward
  `InputStream`-based Java API. Throttles concurrent connections and works
  with Spring Boot without special configuration.
* **DynamicFileDownloader** -- Generate file downloads on the fly by writing
  to an `OutputStream`.
* **ByteArrayUploadField** -- Bind a file upload to a `byte[]` property
  with Binder.

### Tree & TreeTable

* **Tree** -- Visualise hierarchical structures with a simple API.
* **TreeTable** -- Like `TreeGrid` but with an easier population API,
  proper lazy loading, and scrolling-to-item support.

### Other components

* **RichText** -- Display HTML or Markdown content.
* **CustomLayout** -- Render raw HTML while placing Vaadin components inside.
* **[CssGrid](css-grid.html)** -- CSS Grid layout with a typed Java API:
  responsive columns without breakpoints, named areas, subgrid, and cell
  click/drop events for interactive boards and planners.
* **BorderLayout** -- Swing-style layout implemented with CSS Grid.
* **[PagingGrid](paging-grid.html)** -- Traditional paging for Grid, with an
  optional total count and a customisable pagination bar.
* **[PaginationBar](pagination-bar.html)** -- The paging bar of PagingGrid as a
  standalone component, for paging any content such as a list of cards.
* **DefaultButton** -- Primary styling and a click on ENTER, for the one
  action a view is for. The shortcut survives reattaching without stacking, and
  `setEnterShortcutEnabled(false)` turns it off when two of these share a view.
* **DeleteButton** -- Confirmation dialog + error styling to prevent
  accidental clicks.
* **[PrintPdfButton](print-pdf-button.html)** -- Generate a PDF on the
  server and open the browser's native print dialog for it.
* **[LocalizedField](localized-field.html)** -- Edit the language versions of a
  text (`Map<Locale, String>`) with a tab bar or combo box, with optional
  pluggable (e.g. AI) automatic translation.
* **DisclosurePanel**, **Badge**, **VSvg**, and more.
