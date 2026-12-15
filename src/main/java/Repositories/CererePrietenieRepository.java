package Repositories;

import Domain.CererePrietenie;

import java.util.List;

/**
 * Friend request repository with queries that the database answers directly,
 * instead of loading every request and filtering in Java.
 */
public interface CererePrietenieRepository extends RepoInterface<Long, CererePrietenie> {

    /**
     * Finds the requests received by a user, newest first.
     *
     * @param toId id of the receiver
     * @return the requests received by the user, with any status (an empty list if there are none)
     */
    List<CererePrietenie> findReceivedBy(Integer toId);
    /**
     * Checks whether a PENDING request exists between two users, in any direction.
     *
     * @param a id of the first user
     * @param b id of the second user
     * @return true if a PENDING request exists from a to b or from b to a
     */
    boolean existsPendingBetween(Integer a, Integer b);

    /**
     * Finds the requests sent or received by a user.
     *
     * @param userId id of the user
     * @return the requests where the user is the sender or the receiver, with any status
     *         (an empty list if there are none)
     */
    List<CererePrietenie> findByUser(Integer userId);
}
