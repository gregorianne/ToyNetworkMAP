package Repositories;

import Domain.Friendship;
import Domain.rapoarte.UserStat;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Friendship queries needed by the reports, answered by the database
 * so that the 5 million friendships are never loaded in memory.
 */
public interface FriendshipReportRepository {

    /**
     * Finds the ids of the friends of a user.
     *
     * @param userId id of the user
     * @return the ids of the friends (an empty set if the user has no friends)
     */
    Set<Integer> findFriendIds(Integer userId);

    /**
     * Finds every friendship that has at least one end among the given users.
     *
     * @param userIds ids of the users
     * @return the friendships of those users (an empty list if there are none)
     */
    List<Friendship> findFriendshipsOf(Collection<Integer> userIds);

    /**
     * Finds the n users with the most friends; ties are ordered by last name, then first name.
     *
     * @param n how many users to return
     * @return at most n users with their number of friends
     */
    List<UserStat> findTopByFriendCount(int n);
}
