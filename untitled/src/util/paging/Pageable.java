package util.paging;

/**
 * Represents pagination request parameters (zero-based page index and page size).
 */
public class Pageable {
    private final int pageNumber;
    private final int pageSize;

    /**
     * Constructs a new {@code Pageable} instance.
     *
     * @param pageNumber the zero-based page index (must be >= 0)
     * @param pageSize   the maximum number of elements per page (must be > 0)
     * @throws IllegalArgumentException if {@code pageNumber < 0} or {@code pageSize <= 0}
     */
    public Pageable(int pageNumber, int pageSize) {
        if (pageNumber < 0) {
            throw new IllegalArgumentException("Numarul paginii nu poate fi negativ!");
        }
        if (pageSize <= 0) {
            throw new IllegalArgumentException("Dimensiunea paginii trebuie sa fie strict pozitiva!");
        }
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
    }

    /**
     * Returns the zero-based page number.
     *
     * @return the page number
     */
    public int getPageNumber() {
        return pageNumber;
    }

    /**
     * Returns the page size.
     *
     * @return the number of elements per page
     */
    public int getPageSize() {
        return pageSize;
    }
}