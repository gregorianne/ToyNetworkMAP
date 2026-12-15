package Domain.rapoarte;

import Domain.User;

/**
 * Report row for R2: a user and the number of friends they have.
 *
 * @param user       the user
 * @param nrPrieteni number of friends of the user
 */
public record UserStat(User user, long nrPrieteni) {
}
