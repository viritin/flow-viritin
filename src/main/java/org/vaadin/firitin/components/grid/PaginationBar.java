package org.vaadin.firitin.components.grid;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.shared.Registration;
import org.vaadin.firitin.components.button.VButton;
import org.vaadin.firitin.components.orderedlayout.VHorizontalLayout;

import java.io.Serializable;
import java.text.MessageFormat;
import java.util.List;

/**
 * A "traditional" pagination bar: first/previous/next/last buttons, plus
 * numbered page buttons when the total amount of results is known, or a status
 * text when it is not.
 * <p>
 * The bar owns the paging state (current page, page size and optionally the
 * total amount of results) and fetches pages from a {@link PageProvider}. Each
 * fetched page is handed to a page consumer, which shows it. This is how
 * {@link PagingGrid} uses it, but it works with any component that can show a
 * list of items:
 * <pre>{@code
 * VerticalLayout cards = new VerticalLayout();
 * PaginationBar<Person> bar = new PaginationBar<>(
 *         (page, pageSize) -> service.findAll(page, pageSize),
 *         persons -> {
 *             cards.removeAll();
 *             persons.forEach(p -> cards.add(new PersonCard(p)));
 *         });
 * add(bar, cards);
 * }</pre>
 * <p>
 * If the total amount of results is not known, the bar finds the end of the
 * data itself: a page with fewer items than the page size is the last one,
 * and an empty page leaves the previous page shown.
 * <p>
 * The bar is a {@link HorizontalLayout}, so components can be added to it, for
 * example extra actions next to the navigation buttons. For deeper
 * customisation, the buttons are available via getters, and
 * {@link #createPageButton(long, boolean)} and {@link #formatStatus(long, int)}
 * can be overridden.
 *
 * @param <T> the type of items being paged
 */
public class PaginationBar<T> extends VHorizontalLayout {

    /**
     * Fetches one page of items from the backend.
     *
     * @param <T> the type of items
     */
    @FunctionalInterface
    public interface PageProvider<T> extends Serializable {

        /**
         * Returns one page from the backend.
         *
         * @param page     the page number, starting from 0
         * @param pageSize the number of results on a page
         * @return the items on the page, fewer than pageSize (or none) if
         * this is the last page
         */
        List<T> pageRequested(long page, int pageSize);
    }

    /**
     * Fired when the state shown by the bar changes: the current page, the
     * page size, the total amount of results or the status message.
     *
     * @param <T> the type of items being paged
     */
    public static class StateChangeEvent<T> extends ComponentEvent<PaginationBar<T>> {
        public StateChangeEvent(PaginationBar<T> source) {
            super(source, false);
        }

        public long getCurrentPage() {
            return getSource().getCurrentPage();
        }
    }

    private final PaginationBar<T> primary;
    private Registration primaryRegistration;

    private PageProvider<T> pageProvider;
    private SerializableConsumer<List<T>> pageConsumer;
    private long currentPage;
    private int pageSize = 10;
    private Long totalResults;
    private MessageFormat statusMessage = new MessageFormat("Page {0}, showing {1} results per page.");
    private int maxPageButtons = 9;

    private final Button first = new VButton(VaadinIcon.FAST_BACKWARD.create(),
            e -> setCurrentPage(0));
    private final Button previous = new VButton(VaadinIcon.BACKWARDS.create(),
            e -> setCurrentPage(getCurrentPage() - 1));
    private final Button next = new VButton(VaadinIcon.FORWARD.create(),
            e -> setCurrentPage(getCurrentPage() + 1));
    private final Button last = new VButton(VaadinIcon.FAST_FORWARD.create(),
            e -> setCurrentPage(getPageCount() - 1));
    private final Span status = new Span();
    private final VHorizontalLayout pageButtons = new VHorizontalLayout();

    /**
     * Creates a bar without a page provider. Set one with
     * {@link #setPageProvider(PageProvider)} and the consumer showing the pages
     * with {@link #setPageConsumer(SerializableConsumer)}.
     */
    public PaginationBar() {
        this((PaginationBar<T>) null);
    }

    /**
     * Creates a bar that fetches pages from the given provider and hands them
     * to the given consumer. The first page is fetched right away.
     *
     * @param pageProvider the provider fetching pages from the backend
     * @param pageConsumer shows a fetched page, e.g. {@code grid::setItems}
     */
    public PaginationBar(PageProvider<T> pageProvider, SerializableConsumer<List<T>> pageConsumer) {
        this();
        setPageConsumer(pageConsumer);
        setPageProvider(pageProvider);
    }

    /**
     * Creates a bar that shows and controls the paging state of another bar,
     * for example a second bar below a long list. All state (current page,
     * page size, total results...) lives in the primary bar: navigating with
     * this bar navigates the primary one, and setters of this bar delegate to
     * the primary bar.
     *
     * @param primary the bar whose state this bar shows
     */
    public PaginationBar(PaginationBar<T> primary) {
        this.primary = primary;
        add(first, previous);
        space().withComponents(pageButtons, status).space();
        add(next, last);
        alignAll(Alignment.CENTER);
        withFullWidth();
        if (primary != null) {
            addAttachListener(e -> {
                primaryRegistration = primary.addStateChangeListener(ev -> updateState());
                updateState();
            });
            addDetachListener(e -> {
                primaryRegistration.remove();
                primaryRegistration = null;
            });
        }
        updateState();
    }

    /**
     * @return the bar this bar mirrors, or null if this is a primary bar
     */
    public PaginationBar<T> getPrimary() {
        return primary;
    }

    /**
     * Sets the provider used to fetch pages. Resets the bar to the first page
     * and an unknown amount of results, and fetches the first page.
     *
     * @param pageProvider the provider
     */
    public void setPageProvider(PageProvider<T> pageProvider) {
        if (primary != null) {
            primary.setPageProvider(pageProvider);
            return;
        }
        this.pageProvider = pageProvider;
        currentPage = 0;
        totalResults = null;
        fetchPage();
    }

    public PageProvider<T> getPageProvider() {
        return primary != null ? primary.getPageProvider() : pageProvider;
    }

    /**
     * Sets the consumer that shows a fetched page.
     *
     * @param pageConsumer the consumer, e.g. {@code grid::setItems}
     */
    public void setPageConsumer(SerializableConsumer<List<T>> pageConsumer) {
        if (primary != null) {
            primary.setPageConsumer(pageConsumer);
            return;
        }
        this.pageConsumer = pageConsumer;
    }

    public SerializableConsumer<List<T>> getPageConsumer() {
        return primary != null ? primary.getPageConsumer() : pageConsumer;
    }

    /**
     * @return the current page, starting from 0
     */
    public long getCurrentPage() {
        return primary != null ? primary.getCurrentPage() : currentPage;
    }

    /**
     * Moves to the given page and fetches it.
     *
     * @param page the page, starting from 0
     */
    public void setCurrentPage(long page) {
        if (primary != null) {
            primary.setCurrentPage(page);
            return;
        }
        currentPage = Math.max(0, page);
        fetchPage();
    }

    public int getPageSize() {
        return primary != null ? primary.getPageSize() : pageSize;
    }

    /**
     * Sets the number of items on a page and fetches the current page again
     * with the new size.
     *
     * @param pageSize the number of items on a page
     */
    public void setPageSize(int pageSize) {
        if (primary != null) {
            primary.setPageSize(pageSize);
            return;
        }
        if (this.pageSize != pageSize) {
            this.pageSize = pageSize;
            fetchPage();
        }
    }

    /**
     * @return the total amount of results, or null if not (yet) known
     */
    public Long getTotalResults() {
        return primary != null ? primary.getTotalResults() : totalResults;
    }

    /**
     * Defines the size of the whole data set on all pages. If it is known, the
     * bar shows numbered page buttons and the "jump to last page" button
     * becomes usable. If not set, the bar detects it when the end of the data
     * is reached.
     *
     * @param totalResults the amount of results, or null if not known
     */
    public void setTotalResults(Long totalResults) {
        if (primary != null) {
            primary.setTotalResults(totalResults);
            return;
        }
        this.totalResults = totalResults;
        updateState();
    }

    /**
     * @return the number of pages, or null if the total amount of results is
     * not known
     */
    public Long getPageCount() {
        Long total = getTotalResults();
        if (total == null) {
            return null;
        }
        int size = getPageSize();
        return (total + size - 1) / size;
    }

    public MessageFormat getStatusMessage() {
        return primary != null ? primary.getStatusMessage() : statusMessage;
    }

    /**
     * Sets the message format used to format status text when the amount of
     * pages is unknown. Parameter 0 is current page (starting from 1),
     * parameter 1 is page size.
     *
     * @param statusMessage the message
     */
    public void setStatusMessage(MessageFormat statusMessage) {
        if (primary != null) {
            primary.setStatusMessage(statusMessage);
            return;
        }
        this.statusMessage = statusMessage;
        updateState();
    }

    public int getMaxPageButtons() {
        return maxPageButtons;
    }

    /**
     * Sets the maximum number of numbered page buttons shown at once, when the
     * total amount of results is known. With more pages, a window of buttons
     * around the current page is shown. Defaults to 9.
     *
     * @param maxPageButtons the maximum number of page buttons
     */
    public void setMaxPageButtons(int maxPageButtons) {
        this.maxPageButtons = Math.max(1, maxPageButtons);
        updateState();
    }

    /**
     * Fetches the current page again, e.g. after the sort order has changed.
     */
    public void refresh() {
        if (primary != null) {
            primary.refresh();
            return;
        }
        fetchPage();
    }

    /**
     * Adds a listener notified when the state shown by the bar changes.
     *
     * @param listener the listener
     * @return a registration to remove the listener
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Registration addStateChangeListener(ComponentEventListener<StateChangeEvent<T>> listener) {
        return addListener(StateChangeEvent.class, (ComponentEventListener) listener);
    }

    public Button getFirstButton() {
        return first;
    }

    public Button getPreviousButton() {
        return previous;
    }

    public Button getNextButton() {
        return next;
    }

    public Button getLastButton() {
        return last;
    }

    /**
     * @return the status text, shown when the total amount of results is not
     * known
     */
    public Span getStatus() {
        return status;
    }

    /**
     * @return the layout holding the numbered page buttons, shown when the
     * total amount of results is known
     */
    public HorizontalLayout getPageButtons() {
        return pageButtons;
    }

    private void fetchPage() {
        if (pageProvider == null) {
            updateState();
            return;
        }
        List<T> page = pageProvider.pageRequested(currentPage, pageSize);
        if (!page.isEmpty() || currentPage == 0) {
            if (pageConsumer != null) {
                pageConsumer.accept(page);
            }
            if (page.size() < pageSize) {
                // found the end of the data
                totalResults = currentPage * pageSize + page.size();
            }
        } else {
            // past the end of the data, keep showing the previous page
            totalResults = currentPage * pageSize;
            currentPage--;
        }
        updateState();
    }

    /**
     * Updates the buttons and the status text to reflect the current state.
     */
    protected void updateState() {
        final long page = getCurrentPage();
        final Long pages = getPageCount();
        final boolean hasPrev = page > 0;
        first.setEnabled(hasPrev);
        previous.setEnabled(hasPrev);
        if (pages != null) {
            final boolean hasNext = page < pages - 1;
            last.setEnabled(hasNext);
            next.setEnabled(hasNext);
            pageButtons.removeAll();
            long start = 0;
            long end = pages;
            if (pages > maxPageButtons) {
                start = Math.max(0, page - maxPageButtons / 2);
                end = Math.min(pages, start + maxPageButtons);
                start = end - maxPageButtons;
            }
            for (long i = start; i < end; i++) {
                pageButtons.add(createPageButton(i, i == page));
            }
            status.setVisible(false);
            pageButtons.setVisible(true);
        } else {
            last.setEnabled(false);
            next.setEnabled(true);
            status.setText(formatStatus(page, getPageSize()));
            status.setVisible(true);
            pageButtons.setVisible(false);
        }
        fireEvent(new StateChangeEvent<>(this));
    }

    /**
     * Creates a numbered button that moves to the given page.
     *
     * @param page    the page, starting from 0
     * @param current true if this is the current page
     * @return the button
     */
    protected Component createPageButton(long page, boolean current) {
        return new VButton("" + (page + 1), e -> setCurrentPage(page))
                .withEnabled(!current)
                .withThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE, ButtonVariant.LUMO_SMALL);
    }

    /**
     * Formats the status text shown when the total amount of results is not
     * known.
     *
     * @param page     the current page, starting from 0
     * @param pageSize the page size
     * @return the status text
     */
    protected String formatStatus(long page, int pageSize) {
        return getStatusMessage().format(new Object[]{page + 1, pageSize});
    }
}
