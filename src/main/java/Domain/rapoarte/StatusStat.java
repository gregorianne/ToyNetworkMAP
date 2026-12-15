package Domain.rapoarte;

import Domain.FriendRequestStatus;

/**
 * Report row for R4: how many requests of the current user have a given status.
 *
 * @param status the request status
 * @param nr     number of requests with this status
 */
public record StatusStat(FriendRequestStatus status, long nr) {
}
