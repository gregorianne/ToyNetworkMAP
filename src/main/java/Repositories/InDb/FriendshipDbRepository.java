package Repositories.InDb;

import Domain.Friendship;
import Domain.Tuple;
import Repositories.RepoInterface;
import VE.RepositoryException;
import VE.Validator;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FriendshipDbRepository implements RepoInterface<Tuple<Integer, Integer>, Friendship> {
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
}