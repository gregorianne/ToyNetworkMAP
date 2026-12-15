package Repositories.InDb;

import Domain.CererePrietenie;
import Domain.FriendRequestStatus;
//! BEFORE
//import Repositories.RepoInterface;
import Repositories.CererePrietenieRepository;
import VE.RepositoryException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repository for friend requests (table friend_requests).
 */
//! BEFORE
//public class CererePrietenieDbRepository implements RepoInterface<Long, CererePrietenie> {
public class CererePrietenieDbRepository implements CererePrietenieRepository {
    private final String url;
    private final String user;
    private final String password;

    /**
     * @param url      database url
     * @param user     database user
     * @param password database password
     */
    public CererePrietenieDbRepository(String url, String user, String password) {
        this.url = url;
        this.user = user;
        this.password = password;
    }

    @Override
    public Optional<CererePrietenie> findOne(Long id) {
        if (id == null) throw new IllegalArgumentException("id must not be null");
        String sql = "SELECT * FROM friend_requests WHERE id = ?";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la citirea cererii: " + e.getMessage(), e);
        }
    }

    @Override
    public List<CererePrietenie> findAll() {
        String sql = "SELECT * FROM friend_requests ORDER BY id";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<CererePrietenie> requests = new ArrayList<>();
            while (rs.next()) requests.add(mapRow(rs));
            return requests;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la citirea cererilor: " + e.getMessage(), e);
        }
    }

    @Override
    public CererePrietenie save(CererePrietenie entity) {
        if (entity == null) throw new IllegalArgumentException("entity must not be null");
        String sql = "INSERT INTO friend_requests (from_id, to_id, status, date) VALUES (?, ?, ?, ?)";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, entity.getFrom());
            ps.setLong(2, entity.getTo());
            ps.setString(3, entity.getStatus().name());
            ps.setTimestamp(4, Timestamp.valueOf(entity.getDate()));
            ps.executeUpdate();
            return null;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la salvarea cererii: " + e.getMessage(), e);
        }
    }

    @Override
    public CererePrietenie delete(Long id) {
        Optional<CererePrietenie> existing = findOne(id);
        if (existing.isEmpty()) return null;
        String sql = "DELETE FROM friend_requests WHERE id = ?";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
            return existing.get();
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la stergerea cererii: " + e.getMessage(), e);
        }
    }

    @Override
    public CererePrietenie update(CererePrietenie entity) {
        if (entity == null) throw new IllegalArgumentException("entity must not be null");
        String sql = "UPDATE friend_requests SET status = ? WHERE id = ?";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, entity.getStatus().name());
            ps.setLong(2, entity.getId());
            return ps.executeUpdate() == 0 ? entity : null;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la actualizarea cererii: " + e.getMessage(), e);
        }
    }

    /**
     * Finds the requests received by a user, with a WHERE in the database, newest first.
     * old: loaded all requests before picking a few
     * @param toId id of the receiver
     * @return the requests received by the user, with any status (an empty list if there are none)
     * @throws RepositoryException if a database error occurs
     */
    @Override
    public List<CererePrietenie> findReceivedBy(Integer toId) {
        if (toId == null) throw new IllegalArgumentException("toId must not be null");
        String sql = "SELECT * FROM friend_requests WHERE to_id = ? ORDER BY date DESC";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, toId);
            try (ResultSet rs = ps.executeQuery()) {
                List<CererePrietenie> requests = new ArrayList<>();
                while (rs.next()) requests.add(mapRow(rs));
                return requests;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la citirea cererilor primite: " + e.getMessage(), e);
        }
    }

    /**
     * Checks whether a PENDING request exists between two users, in any direction.
     *
     * @param a id of the first user
     * @param b id of the second user
     * @return true if a PENDING request exists from a to b or from b to a
     */
    @Override
    public boolean existsPendingBetween(Integer a, Integer b) {
        if (a == null || b == null) throw new IllegalArgumentException("User IDs must not be null");
        String sql = "SELECT EXISTS (SELECT 1 FROM friend_requests WHERE status = 'PENDING' AND ((from_id = ? AND to_id = ?) OR (from_id = ? AND to_id = ?)))";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, a);
            ps.setInt(2, b);
            ps.setInt(3, b);
            ps.setInt(4, a);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next(); //singurul rand
                return rs.getBoolean(1); //true sau folse
            }
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la verificarea cererii PENDING: " + e.getMessage(), e);
        }
    }

    /**
     * Finds the requests sent or received by a user, with a WHERE in the database.
     *
     * @param userId id of the user (must not be null)
     * @return the requests where the user is the sender or the receiver (an empty list if there are none)
     * @throws IllegalArgumentException if userId is null
     * @throws RepositoryException if a database error occurs
     */
    @Override
    public List<CererePrietenie> findByUser(Integer userId) {
        if (userId == null) throw new IllegalArgumentException("userId must not be null");
        String sql = "SELECT * FROM friend_requests WHERE from_id = ? OR to_id = ?";
        try (Connection con = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                List<CererePrietenie> requests = new ArrayList<>();
                while (rs.next()) requests.add(mapRow(rs));
                return requests;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la citirea cererilor userului: " + e.getMessage(), e);
        }
    }

    private CererePrietenie mapRow(ResultSet rs) throws SQLException {
        CererePrietenie request = new CererePrietenie(
                rs.getInt("from_id"),
                rs.getInt("to_id"),
                FriendRequestStatus.valueOf(rs.getString("status")),
                rs.getTimestamp("date").toLocalDateTime());
        request.setId(rs.getLong("id"));
        return request;
    }
}
