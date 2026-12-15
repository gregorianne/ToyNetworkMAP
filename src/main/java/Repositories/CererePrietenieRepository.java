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
}
