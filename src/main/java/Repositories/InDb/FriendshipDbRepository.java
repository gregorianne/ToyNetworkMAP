package Repositories.InDb;

import Domain.Friendship;
import Domain.Tuple;
import Domain.User;
import Domain.rapoarte.UserStat;
import Repositories.FriendshipReportRepository;
import Repositories.Paged.FriendsPageRepository;
import Repositories.RepoInterface;
import VE.RepositoryException;
import VE.Validator;
import util.paging.Page;
import util.paging.Pageable;

import java.sql.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Optional;

public class FriendshipDbRepository implements RepoInterface<Tuple<Integer, Integer>, Friendship>, FriendsPageRepository,
        FriendshipReportRepository {
    private final Validator<Friendship> validator;
    private final String url;
    private final String user;
    private final String password;

    public FriendshipDbRepository(Validator<Friendship> validator, String url,
                                  String user, String password) {
        this.validator = validator;
        this.url = url;
        this.user = user;
        this.password = password;
    }

    private Friendship mapRow(ResultSet rs) throws SQLException {
        return new Friendship(
                rs.getInt("id1"),
                rs.getInt("id2"),
                rs.getTimestamp("dateOfFriendship").toLocalDateTime());
    }

    @Override
    public Optional<Friendship> findOne(Tuple<Integer, Integer> id) {
        if (id == null) throw new IllegalArgumentException("id must not be null");
        String sql = "SELECT * FROM friendships WHERE id1 = ? AND id2 = ?";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, id.getFirst());
            ps.setLong(2, id.getSecond());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return Optional.of(mapRow(rs));
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la findOne din FriendshipDbRepository", e);
        }
    }

    @Override
    public List<Friendship> findAll() {
        List<Friendship> list = new ArrayList<>();
        String sql = "SELECT * FROM friendships";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapRow(rs));
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la findAll din FriendshipDbRepository", e);
        }
    }

    @Override
    public Friendship save(Friendship entity) {
        if (entity == null) throw new IllegalArgumentException("entity must not be null");
        validator.validate(entity);
        String sql = "INSERT INTO friendships (id1, id2, dateOfFriendship) VALUES (?, ?, ?)";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, entity.getIdUser1());
            ps.setLong(2, entity.getIdUser2());
            ps.setTimestamp(3, Timestamp.valueOf(entity.getDateOfFriendship()));
            ps.executeUpdate();
            return null;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la save din FriendshipDbRepository", e);
        }
    }

    @Override
    public Friendship delete(Tuple<Integer, Integer> id) {
        if (id == null) throw new IllegalArgumentException("id must not be null");
        Optional<Friendship> existing = findOne(id);
        if (existing.isEmpty()) return null;
        String sql = "DELETE FROM friendships WHERE id1 = ? AND id2 = ?";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, id.getFirst());
            ps.setLong(2, id.getSecond());
            ps.executeUpdate();
            return existing.get();
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la delete din FriendshipDbRepository", e);
        }
    }

    @Override
    public Friendship update(Friendship entity) {
        if (entity == null) throw new IllegalArgumentException("entity must not be null");
        validator.validate(entity);
        String sql = "UPDATE friendships SET dateOfFriendship = ? WHERE id1 = ? AND id2 = ?";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(entity.getDateOfFriendship()));
            ps.setLong(2, entity.getIdUser1());
            ps.setLong(3, entity.getIdUser2());
            int rows = ps.executeUpdate();
            return rows == 0 ? entity : null;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la update din FriendshipDbRepository", e);
        }
    }

    private User mapUserRow(ResultSet rs) throws SQLException {
        User u = new User(
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("first_name"),
                rs.getString("last_name"));
        u.setId(rs.getInt("id"));
        return u;
    }

    /**
     * Returns one page of friends of the given user, ordered by friend id.
     * Pagination is done in SQL (LIMIT/OFFSET), using a single JOIN query for the page
     * and a count query on the same connection.
     *
     * @param userId   id of the user whose friends are requested (must not be null)
     * @param pageable page number (zero-based) and page size
     * @return a page with the friends on the requested page and the total number of friends
     * @throws IllegalArgumentException if userId is null, page number is negative or page size is not positive
     * @throws RepositoryException if a database error occurs
     */
    @Override
    public Page<User> findFriendsOnPage(Integer userId, Pageable pageable) {
        if (userId == null) throw new IllegalArgumentException("userId must not be null");
        if (pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0) {
            throw new IllegalArgumentException("page number must be >= 0 and page size must be > 0");
        }

        String pageSql =
                "SELECT u.* FROM friendships f " +
                        "JOIN users u ON u.id = CASE WHEN f.id1 = ? THEN f.id2 ELSE f.id1 END " +
                        "WHERE f.id1 = ? OR f.id2 = ? " +
                        "ORDER BY u.id LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) AS total FROM friendships WHERE id1 = ? OR id2 = ?";

        List<User> friends = new ArrayList<>();
        try (Connection con = DriverManager.getConnection(url, user, password)) {
            try (PreparedStatement ps = con.prepareStatement(pageSql)) {
                ps.setLong(1, userId);
                ps.setLong(2, userId);
                ps.setLong(3, userId);
                ps.setInt(4, pageable.getPageSize());
                ps.setInt(5, pageable.getPageNumber() * pageable.getPageSize());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) friends.add(mapUserRow(rs));
                }
            }

            int total = 0;
            try (PreparedStatement ps = con.prepareStatement(countSql)) {
                ps.setLong(1, userId);
                ps.setLong(2, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) total = rs.getInt("total");
                }
            }
            return new Page<>(friends, total);
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la findFriendsOnPage din FriendshipDbRepository: " + e.getMessage(), e);
        }
    }

    /**
     * Finds the ids of the friends of a user with one indexed query.
     *
     * @param userId id of the user (must not be null)
     * @return the ids of the friends (an empty set if the user has no friends)
     * @throws IllegalArgumentException if userId is null
     * @throws RepositoryException if a database error occurs
     */
    @Override
    public Set<Integer> findFriendIds(Integer userId) {
        if (userId == null) throw new IllegalArgumentException("userId must not be null");
        String sql = "SELECT CASE WHEN id1 = ? THEN id2 ELSE id1 END AS friend " +
                "FROM friendships WHERE id1 = ? OR id2 = ?";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, userId);
            ps.setLong(3, userId);
            try (ResultSet rs = ps.executeQuery()) {
                Set<Integer> ids = new HashSet<>();
                while (rs.next()) ids.add(rs.getInt("friend"));
                return ids;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la findFriendIds din FriendshipDbRepository: " + e.getMessage(), e);
        }
    }

    /**
     * Finds every friendship that has at least one end among the given users.
     * The ids are sent as one SQL array, so this is a single query.
     *
     * @param userIds ids of the users (must not be null)
     * @return the friendships of those users (an empty list if userIds is empty)
     * @throws IllegalArgumentException if userIds is null
     * @throws RepositoryException if a database error occurs
     */
    @Override
    public List<Friendship> findFriendshipsOf(Collection<Integer> userIds) {
        if (userIds == null) throw new IllegalArgumentException("userIds must not be null");
        if (userIds.isEmpty()) return List.of();
        String sql = "SELECT * FROM friendships WHERE id1 = ANY(?) OR id2 = ANY(?)";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            Array ids = con.createArrayOf("bigint", userIds.stream().map(Integer::longValue).toArray());
            ps.setArray(1, ids);
            ps.setArray(2, ids);
            try (ResultSet rs = ps.executeQuery()) {
                List<Friendship> list = new ArrayList<>();
                while (rs.next()) list.add(mapRow(rs));
                return list;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la findFriendshipsOf din FriendshipDbRepository: " + e.getMessage(), e);
        }
    }

    /**
     * Finds the n users with the most friends. The counting is done by the database
     * (GROUP BY), so the friendships are not loaded in memory.
     *
     * @param n how many users to return (must be positive)
     * @return at most n users with their number of friends, most friends first,
     *         ties ordered by last name and first name
     * @throws IllegalArgumentException if n is not positive
     * @throws RepositoryException if a database error occurs
     */
    @Override
    public List<UserStat> findTopByFriendCount(int n) {
        if (n <= 0) throw new IllegalArgumentException("n must be positive");
        String sql =
                "WITH counts AS (" +
                        "  SELECT id, count(*) AS nr FROM (" +
                        "    SELECT id1 AS id FROM friendships UNION ALL SELECT id2 FROM friendships" +
                        "  ) ends GROUP BY id) " +
                        "SELECT u.*, c.nr FROM counts c JOIN users u ON u.id = c.id " +
                        "ORDER BY c.nr DESC, u.last_name, u.first_name LIMIT ?";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, n);
            try (ResultSet rs = ps.executeQuery()) {
                List<UserStat> top = new ArrayList<>();
                while (rs.next()) top.add(new UserStat(mapUserRow(rs), rs.getLong("nr")));
                return top;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la findTopByFriendCount din FriendshipDbRepository: " + e.getMessage(), e);
        }
    }
}