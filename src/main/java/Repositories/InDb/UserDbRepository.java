package Repositories.InDb;

import util.paging.Page;
import util.paging.Pageable;
import Domain.User;
import Repositories.Paged.UserPageRepository;
import VE.RepositoryException;
import VE.Validator;

import java.sql.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

//public class UserDbRepository implements RepoInterface<Integer, User> {
public class UserDbRepository implements UserPageRepository {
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
     * Caută un utilizator după username, cu un WHERE în baza de date.
     *
     * @param username   username-ul căutat
     * @return           utilizatorul, sau Optional.empty() dacă niciun utilizator nu are acest username
     * @throws RepositoryException   dacă apare o eroare la baza de date
     */
    @Override                                   // implementează metoda declarată în interfața UserRepository
    public Optional<User> findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";

        // try-with-resources: conexiunea și comanda se închid singure la final, chiar dacă apare o eroare
        try (Connection con = DriverManager.getConnection(url, dbUser, dbPassword);   // deschide conexiunea
             PreparedStatement ps = con.prepareStatement(sql)) {                      // pregătește comanda

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {   // rulează interogarea; rs = rândurile primite
                // rs.next() trece la primul rând și spune dacă există
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            // GUI-ul o afișează cu MessageAlert
            throw new RepositoryException("Eroare la findByUsername din UserDbRepository", e);
        }
    }

    /**
     * Finds several users with a single query; the ids are sent as one SQL array.
     *
     * @param ids ids of the users (must not be null)
     * @return the users found, by id (an empty map if ids is empty)
     * @throws IllegalArgumentException if ids is null
     * @throws RepositoryException if a database error occurs
     */
    @Override
    public Map<Integer, User> findByIds(Collection<Integer> ids) {
        if (ids == null) throw new IllegalArgumentException("ids must not be null");
        Map<Integer, User> users = new HashMap<>();
        if (ids.isEmpty()) return users;
        String sql = "SELECT * FROM users WHERE id = ANY(?)";
        try (Connection con = DriverManager.getConnection(url, dbUser, dbPassword);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setArray(1, con.createArrayOf("bigint", ids.stream().map(Integer::longValue).toArray()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User u = mapRow(rs);
                    users.put(u.getId(), u);
                }
            }
            return users;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la findByIds din UserDbRepository", e);
        }
    }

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
     * Saves a new user. The database generates the id, which is then set on the given entity.
     *
     * @param entity the user to save; must not be null
     * @return null if the user was saved (the contract of RepoInterface.save)
     * @throws IllegalArgumentException if entity is null
     * @throws VE.ValidationException if the user is not valid
     * @throws RepositoryException if a database error occurs
     */
    @Override
    public User save(User entity) {
        if (entity == null)
            throw new IllegalArgumentException("entity must not be null");

        validator.validate(entity);

        // RETURNING id: the database sends back the id it generated
        String sql = "INSERT INTO users (username, email, first_name, last_name) VALUES (?, ?, ?, ?) RETURNING id";

        try (Connection con = DriverManager.getConnection(url, dbUser, dbPassword);
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, entity.getUsername());
            ps.setString(2, entity.getEmail());
            ps.setString(3, entity.getFirst_name());
            ps.setString(4, entity.getLast_name());

            try (ResultSet rs = ps.executeQuery()) {
                rs.next(); // the single row with the new id
                entity.setId(rs.getInt("id"));
            }
            return null;

        } catch (SQLException e) {
            throw new RepositoryException(
                    "Eroare la save din UserDbRepository: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean usernameTaken(String username, int exceptId) {
        if (username == null) throw new IllegalArgumentException("username must not be null");
        String sql = "SELECT EXISTS (SELECT 1 FROM users WHERE username = ? AND id <> ?)";
        try (Connection con = DriverManager.getConnection(url, dbUser, dbPassword);
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setInt(2, exceptId);

            try (ResultSet rs = ps.executeQuery()) {
                rs.next(); //singurul rand
                return rs.getBoolean(1); //true sau folse
            }

        } catch (SQLException e) {
            throw new RepositoryException(
                    "Eroare la usernameTaken din UserDbRepository: " + e.getMessage(), e);
        }
    }

    /**
     * Returns the largest user id, computed by the database.
     *
     * @return the largest user id, or 1000 if there are no users
     * @throws RepositoryException if a database error occurs
     */
    @Override
    public int maxId() {
        // MAX uses the primary key index; COALESCE gives 1000 when the table is empty
        String sql = "SELECT COALESCE(MAX(id), 1000) FROM users";
        try (Connection con = DriverManager.getConnection(url, dbUser, dbPassword);
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next(); //singurul rand
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new RepositoryException(
                    "Eroare la maxId din UserDbRepository: " + e.getMessage(), e);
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
     * Returns one page of users, ordered by id.
     *
     * @param pageable page number (zero-based) and page size
     * @return a page with the users on the requested page and the total number of users
     * @throws IllegalArgumentException if page number is negative or page size is not positive
     * @throws RepositoryException if a database error occurs
     */
    @Override
    public Page<User> findAllOnPage(Pageable pageable) {
        if (pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0) {
            throw new IllegalArgumentException("page number must be >= 0 and page size must be > 0");
        }

        List<User> users = new ArrayList<>();
        String interogarePagina = "SELECT * FROM users ORDER BY id LIMIT ? OFFSET ?";
        String interogareNumUtilizatori = "SELECT count(*) AS total FROM users";

        try (Connection con = DriverManager.getConnection(url, dbUser, dbPassword)) {
            try (PreparedStatement ps = con.prepareStatement(interogarePagina)) {
                ps.setInt(1, pageable.getPageSize());
                ps.setInt(2, pageable.getPageNumber() * pageable.getPageSize());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) users.add(mapRow(rs));
                }
            }

            int total = 0;
            try (PreparedStatement ps = con.prepareStatement(interogareNumUtilizatori);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) total = rs.getInt("total");
            }
            return new Page<>(users, total);
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la findAllOnPage din UserDbRepository: " + e.getMessage(), e);
        }
    }
}