package Repositories.Paged;

import Domain.User;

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
}
