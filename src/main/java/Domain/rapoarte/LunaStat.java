package Domain.rapoarte;

import java.time.YearMonth;

/**
 * Report row for R4: how many new friendships the current user made in a month.
 *
 * @param luna the month
 * @param nr   number of friendships created in that month
 */
public record LunaStat(YearMonth luna, long nr) {
}
