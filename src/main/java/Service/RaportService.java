package Service;

import Domain.CererePrietenie;
import Domain.FriendRequestStatus;
import Domain.Friendship;
import Domain.rapoarte.IstoricItem;
import Domain.rapoarte.LunaStat;
import Domain.rapoarte.StatusStat;
import Domain.rapoarte.Sugestie;
import Domain.Tuple;
import Domain.User;
import Domain.rapoarte.UserStat;
import Repositories.CererePrietenieRepository;
import Repositories.FriendshipReportRepository;
import Repositories.Paged.UserPageRepository;
import Repositories.RepoInterface;
import VE.ValidationException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Computes the reports R1-R4 for the current user.
 * <p>
 * The database brings only the rows around the current user (their friendships and requests),
 * then the reports are computed with streams. With a MEMORY or FILE repository the friendships
 * come from {@link RepoInterface#stream()}, the stream implementation from the seminar.
 * The results are records, never maps, so the GUI only displays them.
 */
public class RaportService {
    private final RepoInterface<Integer, User> userRepo;
    private final RepoInterface<Tuple<Integer, Integer>, Friendship> friendshipRepo;
    private final CererePrietenieRepository requestRepo;

    /**
     * @param userRepo       repository of the users
     * @param friendshipRepo repository of the friendships
     * @param requestRepo    repository of the friend requests
     */
    public RaportService(RepoInterface<Integer, User> userRepo,
                         RepoInterface<Tuple<Integer, Integer>, Friendship> friendshipRepo,
                         CererePrietenieRepository requestRepo) {
        this.userRepo = userRepo;
        this.friendshipRepo = friendshipRepo;
        this.requestRepo = requestRepo;
    }

    /**
     * R1. History of a user between two dates (both included): the friendships created
     * and the requests sent or received, in chronological order.
     *
     * @param userId id of the current user
     * @param from   first day of the period
     * @param to     last day of the period
     * @return the events of the period, oldest first (an empty list if there are none)
     * @throws ValidationException if a date is missing, the period is invalid or the user does not exist
     */
    public List<IstoricItem> istoric(int userId, LocalDate from, LocalDate to) {
        if (from == null || to == null)
            throw new ValidationException("Alege ambele date ale perioadei!");
        if (from.isAfter(to))
            throw new ValidationException("Data de inceput este dupa data de sfarsit!");
        findUser(userId);
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();

        List<Friendship> prieteniiPerioadei = friendshipsOf(List.of(userId)).stream()
                .filter(f -> inPeriod(f.getDateOfFriendship(), start, end))
                .toList();
        List<CererePrietenie> cereriPerioadei = requestRepo.findByUser(userId).stream()
                .filter(c -> inPeriod(c.getDate(), start, end))
                .toList();

        // all the other users of the period, loaded with one query
        Map<Integer, User> users = findUsers(Stream.concat(
                        prieteniiPerioadei.stream().map(f -> otherEnd(f, userId)),
                        cereriPerioadei.stream().map(c -> c.getFrom() == userId ? c.getTo() : c.getFrom()))
                .collect(Collectors.toSet()));

        Stream<IstoricItem> prietenii = prieteniiPerioadei.stream()
                .map(f -> new IstoricItem(f.getDateOfFriendship(), "Prietenie",
                        users.get(otherEnd(f, userId)), null));
        Stream<IstoricItem> cereri = cereriPerioadei.stream()
                .map(c -> c.getFrom() == userId
                        ? new IstoricItem(c.getDate(), "Cerere trimisa", users.get(c.getTo()), c.getStatus())
                        : new IstoricItem(c.getDate(), "Cerere primita", users.get(c.getFrom()), c.getStatus()));

        return Stream.concat(prietenii, cereri)
                .sorted(Comparator.comparing(IstoricItem::data))
                .toList();
    }

    /**
     * R2. The n users with the most friends; ties are ordered by last name, then first name.
     *
     * @param n how many users to return
     * @return at most n users with their number of friends
     * @throws ValidationException if n is not positive
     */
    public List<UserStat> topUtilizatori(int n) {
        if (n <= 0) throw new ValidationException("N trebuie sa fie pozitiv!");
        Comparator<UserStat> order = Comparator.comparingLong(UserStat::nrPrieteni).reversed()
                .thenComparing(s -> s.user().getLast_name())
                .thenComparing(s -> s.user().getFirst_name());

        // the database counts the 5 million friendships (GROUP BY) and sends only the top n
        if (friendshipRepo instanceof FriendshipReportRepository dbRepo)
            return dbRepo.findTopByFriendCount(n).stream()
                    .sorted(order)
                    .toList();

        // MEMORY / FILE: every friendship gives one point to each of its two users
        Map<Integer, Long> counts = friendshipRepo.stream()
                .flatMap(f -> Stream.of(f.getIdUser1(), f.getIdUser2()))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        Map<Integer, User> users = findUsers(counts.keySet());
        return counts.entrySet().stream()
                .map(e -> new UserStat(users.get(e.getKey()), e.getValue()))
                .sorted(order)
                .limit(n)
                .toList();
    }

    /**
     * R3. Friend suggestions: friends of friends who are not already friends with the user,
     * ordered by the number of mutual friends (most first).
     *
     * @param userId id of the current user
     * @param limit  maximum number of suggestions
     * @return the suggestions with their number of mutual friends (an empty list if there are none)
     * @throws ValidationException if the user does not exist or limit is not positive
     */
    public List<Sugestie> sugestii(int userId, int limit) {
        if (limit <= 0) throw new ValidationException("Numarul de sugestii trebuie sa fie pozitiv!");
        findUser(userId);
        Set<Integer> prieteni = friendIdsOf(userId);

        // only the friendships of the user's friends are loaded, not the whole table
        List<Map.Entry<Integer, Long>> top = friendshipsOf(prieteni).stream()
                // the end that is not the friend; if both ends are friends, the filter drops it
                .map(f -> prieteni.contains(f.getIdUser1()) ? f.getIdUser2() : f.getIdUser1())
                .filter(id -> id != userId && !prieteni.contains(id))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<Integer, Long>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .toList();

        // the suggested users, loaded with one query
        Map<Integer, User> users = findUsers(top.stream().map(Map.Entry::getKey).toList());
        return top.stream()
                .map(e -> new Sugestie(users.get(e.getKey()), e.getValue()))
                .toList();
    }

    /**
     * R4 (part 1). Number of requests of the user (sent or received) for every status.
     * Statuses with no request appear with 0.
     *
     * @param userId id of the current user
     * @return one row for every status, in the order PENDING, APPROVED, REJECTED
     * @throws ValidationException if the user does not exist
     */
    public List<StatusStat> cereriPeStatus(int userId) {
        findUser(userId);
        Map<FriendRequestStatus, Long> counts = requestRepo.findByUser(userId).stream()
                .collect(Collectors.groupingBy(CererePrietenie::getStatus, Collectors.counting()));
        return Arrays.stream(FriendRequestStatus.values())
                .map(s -> new StatusStat(s, counts.getOrDefault(s, 0L)))
                .toList();
    }

    /**
     * R4 (part 2). Number of new friendships of the user in every month.
     *
     * @param userId id of the current user
     * @return one row for every month with at least one friendship, oldest month first
     *         (an empty list if the user has no friends)
     * @throws ValidationException if the user does not exist
     */
    public List<LunaStat> prieteniiPeLuni(int userId) {
        findUser(userId);
        return friendshipsOf(List.of(userId)).stream()
                .collect(Collectors.groupingBy(f -> YearMonth.from(f.getDateOfFriendship()),
                        TreeMap::new, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new LunaStat(e.getKey(), e.getValue()))
                .toList();
    }

    private Set<Integer> friendIdsOf(int userId) {
        if (friendshipRepo instanceof FriendshipReportRepository dbRepo)
            return dbRepo.findFriendIds(userId);
        return friendshipsOf(List.of(userId)).stream()
                .map(f -> otherEnd(f, userId))
                .collect(Collectors.toSet());
    }

    private List<Friendship> friendshipsOf(Collection<Integer> userIds) {
        if (friendshipRepo instanceof FriendshipReportRepository dbRepo)
            return dbRepo.findFriendshipsOf(userIds);
        // MEMORY / FILE: the stream from the seminar (RepoInterface.stream)
        return friendshipRepo.stream()
                .filter(f -> userIds.contains(f.getIdUser1()) || userIds.contains(f.getIdUser2()))
                .toList();
    }

    private static int otherEnd(Friendship f, int userId) {
        return f.getIdUser1() == userId ? f.getIdUser2() : f.getIdUser1();
    }

    private static boolean inPeriod(LocalDateTime moment, LocalDateTime start, LocalDateTime end) {
        return !moment.isBefore(start) && moment.isBefore(end);
    }

    /**
     * Loads several users at once: one query for a database repository.
     */
    private Map<Integer, User> findUsers(Collection<Integer> ids) {
        if (userRepo instanceof UserPageRepository dbRepo)
            return dbRepo.findByIds(ids);
        return ids.stream()
                .map(userRepo::findOne)
                .flatMap(Optional::stream)
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    private User findUser(int id) {
        return userRepo.findOne(id)
                .orElseThrow(() -> new ValidationException("Userul " + id + " nu exista"));
    }
}
