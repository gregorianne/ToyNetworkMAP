package util.paging;

public class Page<E> {
    private final Iterable<E> elementsOnPage;
    private final int totalNumberOfElements;

    /**
     * Constructs a new Page instance
     * @param elementsOnPage the elements contained in the current page
     * @param totalNumberOfElements total number of elements available across all pages
     */
    public Page(Iterable<E> elementsOnPage, int totalNumberOfElements) {
        this.elementsOnPage = elementsOnPage;
        this.totalNumberOfElements = totalNumberOfElements;
    }

    /**
     * @return the elements on the current page
     */
    public Iterable<E> getElementsOnPage() {
        return elementsOnPage;
    }

    /**
     * @return the total number of elements across all pages
     */
    public int getTotalNumberOfElements() {
        return totalNumberOfElements;
    }
}