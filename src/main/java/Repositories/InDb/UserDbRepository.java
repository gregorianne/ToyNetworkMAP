package Repositories.InDb;

import Domain.Page;
import Domain.Pageable;
import Domain.User;
import Repositories.PageRepository;
import Repositories.RepoInterface;
import VE.RepositoryException;
import VE.Validator;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Schelet pentru repo din baza de date
 */
//public class UserDbRepository implements RepoInterface<Integer, User> {
public class UserDbRepository implements PageRepository<Integer, User> {
    private final Validator<User> validator;
    private final String url;
    private final String dbUser;
    private final String dbPassword;

    /**
     * @param validator validator pr utilizatori
     * @param url       the database url (db.url)
     * @param user      the database dbUser (db.dbUser)
     * @param password  the database password (db.password)
     */
    public UserDbRepository(Validator<User> validator, String url, String user, String password) {
        this.validator = validator;
        this.url = url;
        this.dbUser = user;
        this.dbPassword = password;
    }

    /*
    * INTERZIS
    * String sql = "SELECT * FROM users WHERE username = '" + username + "'";
    * Statement st = con.createStatement();
    * Dacă username conține instrucțiuni SQL, acestea pot modifica interogarea
    * */
    /**
     * Returneaza un utilizator cu id-ul cerut din baza de date
     * @param id -the id of the entity to be returned
     *           id must not be null
     * @return Un OPtional cu User daca exista, null altfel
     */
    @Override
    public Optional<User> findOne(Integer id) {
        if (id == null) throw new IllegalArgumentException("id must not be null");

        String sql = "SELECT * FROM users WHERE id = ?"; //'?' este un loc rezervat pt valoare

        //metoda prin care Java se conecteaza la PostgreSQL
        try (Connection con = DriverManager.getConnection(url, dbUser, dbPassword);
             //obiect JDBC care permite executarea unei interogări SQL cu parametri
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setLong(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    User u = new User(
                            rs.getString("username"),
                            rs.getString("email"),
                            rs.getString("first_name"),
                            rs.getString("last_name"));
                    u.setId(rs.getInt("id"));
                    return Optional.of(u);
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la FindOne din UserDbRepository", e);
        }
    }

    /**
     * Returneaza un user pe baza liniei preluate din baza de date
     * @param rs ResultSet al interogarii
     * @return Obiect User cu datele din rs
     * @throws SQLException daca datele nu sunt corecte sau altceva a intervenit
     */
    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User(
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("first_name"),
                rs.getString("last_name"));
        u.setId(rs.getInt("id"));
        return u;
    }

    /**
     * Returneaza o lista cu toti utilizatorii din baza de date
     * @return o lista care contine obiecte User
     */
    @Override
    public List<User> findAll() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users";
        try (Connection con = DriverManager.getConnection(url, dbUser, dbPassword);
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) users.add(mapRow(rs));
            return users;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la findAll din UserDbRepository", e);
        }
    }

    /**
     * Salveaza un nou user in baza de date
     * @param entity entity must be not null
     * @return null daca nu s a efectuat cu succes, entitatea daca totul e ok
     */
    @Override
    public User save(User entity) {
        if (entity == null)
            throw new IllegalArgumentException("entity must not be null");

        validator.validate(entity);

        String sql = "INSERT INTO users (username, email, first_name, last_name) VALUES (?, ?, ?, ?)";

        try (Connection con = DriverManager.getConnection(url, dbUser, dbPassword);
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, entity.getUsername());
            ps.setString(2, entity.getEmail());
            ps.setString(3, entity.getFirst_name());
            ps.setString(4, entity.getLast_name());

            ps.executeUpdate();
            //TODO return user
            return null;

        } catch (SQLException e) {
            throw new RepositoryException(
                    "Eroare la save din UserDbRepository: " + e.getMessage(), e);
        }
    }

    /**
     * Sterge un utilizator din baza de date pe baza id-ului
     * @param id id must be not null
     * @return null daca nu s a efectuat cu succes, entitatea daca totul e ok
     */
    @Override
    public User delete(Integer id) {
        if (id == null) throw new IllegalArgumentException("id must not be null");

        Optional<User> existing = findOne(id);
        if (existing.isEmpty()) return null;

        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection con = DriverManager.getConnection(url, dbUser, dbPassword);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, id); //pt ca e bigint
            ps.executeUpdate();
            return existing.get();
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la delete din UserDbRepository", e);
        }
    }

    /**
     * Schimba datele unui user dupa id-ul primit
     * @param entity entity must not be null
     * @return null daca nu s a efectuat cu succes, entitatea daca totul e ok
     */
    @Override
    public User update(User entity) {
        if (entity == null) throw new IllegalArgumentException("entity must not be null");
        validator.validate(entity);

        String sql = "UPDATE users SET username = ?, email = ?, first_name = ?, last_name = ? WHERE id = ?";
        try (Connection con = DriverManager.getConnection(url, dbUser, dbPassword);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, entity.getUsername());
            ps.setString(2, entity.getEmail());
            ps.setString(3, entity.getFirst_name());
            ps.setString(4, entity.getLast_name());
            ps.setLong(5, entity.getId());
            int rows = ps.executeUpdate();
            return rows == 0 ? entity : null;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la update din UserDbRepository", e);
        }
    }

    /**
     * Lab 6: extins aici
     * Returneaza o pagina speficata de metadate
     * @param pageable pagination metadata (page number and page size)
     * @return pagina paramterilor specificati de obiectul pageable
     */
    @Override
    public Page<User> findAllOnPage(Pageable pageable) {
        if (pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0) {
            throw new IllegalArgumentException("page number must be >= 0 and page size must be > 0");
        }

        List<User> users = new ArrayList<>();
        String pageSql = "SELECT id, username, first_name, last_name, email, birth_date FROM users ORDER BY id LIMIT ? OFFSET ?";
        String countSql = "SELECT count(*) as total FROM users";

        try (Connection connection = DriverManager.getConnection(this.url, this.dbUser, this.dbPassword)) {
            try (PreparedStatement pageStatement = connection.prepareStatement(pageSql)) {
                pageStatement.setInt(1, pageable.getPageSize());
                pageStatement.setInt(2, pageable.getPageNumber() * pageable.getPageSize());

                try (ResultSet resultSet = pageStatement.executeQuery()) {
                    while (resultSet.next()) {
                        Integer id = resultSet.getInt("id");
                        String username = resultSet.getString("username");
                        String firstName = resultSet.getString("first_name");
                        String lastName = resultSet.getString("last_name");
                        String email = resultSet.getString("email");

                        User user = new User(username, firstName, lastName, email);
                        users.add(user);
                    }
                }
            }

            int totalCount = 0;
            try (PreparedStatement countStatement = connection.prepareStatement(countSql);
                 ResultSet countResult = countStatement.executeQuery()) {
                if (countResult.next()) {
                    totalCount = countResult.getInt("total");
                }
            }

            return new Page<>(users, totalCount);
        }

        catch (SQLException e) {
            throw new RepositoryException("database error while fetching paginated users: " + e.getMessage(), e);
        }
    }

//    @Override
//    public List<User> findAll() {
//        throw new UnsupportedOperationException("UserDbRepository.findAll - laboratorul 6");
//    }
//
//    @Override
//    public User save(User entity) {
//        throw new UnsupportedOperationException("UserDbRepository.save - laboratorul 6");
//    }
//
//    @Override
//    public User delete(Integer id) {
//        throw new UnsupportedOperationException("UserDbRepository.delete - laboratorul 6");
//    }
//
//    @Override
//    public User update(User entity) {
//        throw new UnsupportedOperationException("UserDbRepository.update - laboratorul 6");
//    }
}