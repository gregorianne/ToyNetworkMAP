package Domain.rapoarte;

import Domain.User;

/**
 * Report row for R3: a suggested friend and the number of friends shared with the current user.
 *
 * @param user           the suggested user (a friend of a friend, not yet a friend)
 * @param prieteniComuni number of mutual friends
 */
public record Sugestie(User user, long prieteniComuni) {
}
