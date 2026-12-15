package Repositories.Paged;

import Domain.User;
import util.paging.Page;
import util.paging.Pageable;

/**
 * Repository that can return the friends of a user page by page.
 */
@FunctionalInterface
public interface FriendsPageRepository {
    /**
     * Returns one page of friends of the given user.
     *
     * @param userId   id of the user whose friends are requested
     * @param pageable page number (zero-based) and page size
     * @return the friends on the requested page and the total number of friends
     */
    Page<User> findFriendsOnPage(Integer userId, Pageable pageable);
}