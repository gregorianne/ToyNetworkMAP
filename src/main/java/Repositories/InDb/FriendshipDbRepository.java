package Repositories.InDb;

import Domain.Friendship;
import Domain.Tuple;
import Domain.User;
import Repositories.Paged.FriendsPageRepository;
import Repositories.RepoInterface;
import VE.RepositoryException;
import VE.Validator;
import util.paging.Page;
import util.paging.Pageable;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FriendshipDbRepository implements RepoInterface<Tuple<Integer, Integer>, Friendship>, FriendsPageRepository {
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
}