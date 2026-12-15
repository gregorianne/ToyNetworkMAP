package Repositories.Paged;

import Domain.Entity;
import Repositories.RepoInterface;
import util.paging.Page;
import util.paging.Pageable;

/**
 * Extension of {@link RepoInterface} that supports paginated retrieval of entities
 * @param <ID> the type of entity identifier
 * @param <E> the type of entity
 */
public interface PageRepository<ID, E extends Entity<ID>> extends RepoInterface<ID, E> {
    /**
     * Retrieves a page of entities based on the provided pagination parameters
     * @param pageable pagination metadata (page number and page size)
     * @return a {@link Page} containing the elements of the requested page and the total element count
     */
    Page<E> findAllOnPage(Pageable pageable);
}