package util.paging;

/**
 * Represents a single page of results along with the total number of available elements.
 *
 * @param <E> the type of elements contained in the page
 */
public class Page<E> {
    private final Iterable<E> elementsOnPage;
    private final int totalNumberOfElements;

    /**
     * Constructs a new {@code Page} with the elements on the current page and total element count.
     *
     * @param elementsOnPage        the elements belonging to this page
     * @param totalNumberOfElements the total number of elements across all pages
     */
    public Page(Iterable<E> elementsOnPage, int totalNumberOfElements) {
        this.elementsOnPage = elementsOnPage;
        this.totalNumberOfElements = totalNumberOfElements;
    }

    /**
     * Returns the elements on the current page.
     *
     * @return an {@link Iterable} of elements on this page
     */
    public Iterable<E> getElementsOnPage() {
        return elementsOnPage;
    }

    /**
     * Returns the total number of elements across all pages.
     *
     * @return the total element count
     */
    public int getTotalNumberOfElements() {
        return totalNumberOfElements;
    }
}