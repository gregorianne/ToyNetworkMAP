package Repositories.InDb;

import Domain.CererePrietenie;
import Domain.FriendRequestStatus;
import Repositories.RepoInterface;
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
public class CererePrietenieDbRepository implements RepoInterface<Long, CererePrietenie> {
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
