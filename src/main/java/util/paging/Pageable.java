package util.paging;

/**
 * Encapsulates pagination parameters (page index and page size)
 */
public class Pageable {
    private final int pageNumber;
    private final int pageSize;

    /**
     * Constructs a new Pageable instance
     * @param pageNumber zero-based page index (must be >= 0)
     * @param pageSize number of elements per page (must be > 0)
     */
    public Pageable(int pageNumber, int pageSize) {
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
    }

    /**
     * @return the zero-based page number
     */
    public int getPageNumber() {
        return pageNumber;
    }

    /**
     * @return the maximum number of elements per page
     */
    public int getPageSize() {
        return pageSize;
    }
}