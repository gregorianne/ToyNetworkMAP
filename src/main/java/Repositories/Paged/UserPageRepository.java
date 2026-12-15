package Repositories.Paged;

import Domain.User;
import VE.RepositoryException;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/**
 * User repository with queries that the database answers directly,
 * instead of loading every user and searching in Java.
 */
public interface UserPageRepository extends PageRepository<Integer, User> {

    /**
     * Finds a user by username.
     *
     * @param username the username to look for
     * @return the user, or Optional.empty() if no user has this username
     */
    Optional<User> findByUsername(String username);

    /**
     * Checks whether a username is already used by another user.
     *
     * @param username the username to check
     * @param exceptId id of a user to ignore (the user being updated); -1 when adding a new user
     * @return true if another user already has this username
     * @throws RepositoryException if a database error occurs
     */
    boolean usernameTaken(String username, int exceptId);

    /**
     * Returns the largest user id.
     *
     * @return the largest user id, or 1000 if there are no users
     * @throws RepositoryException if a database error occurs
     */
    int maxId();

    /**
     * Finds several users with a single query.
     *
     * @param ids ids of the users
     * @return the users found, by id (ids with no user are missing from the map)
     * @throws RepositoryException if a database error occurs
     */
    Map<Integer, User> findByIds(Collection<Integer> ids);
}
