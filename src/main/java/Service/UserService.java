package Service;
import Domain.Entity;
import Domain.Friendship;
import Domain.Tuple;
import Domain.User;
import Repositories.Paged.PageRepository;
import Repositories.RepoInterface;
import Repositories.Paged.UserPageRepository;
import VE.*;
import util.observer.Observable;
import util.paging.Page;
import util.paging.Pageable;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * operatii pentru useri: adăugare și ștergere.
 * Garantează unicitatea id-ului și a username-ului.
 */
public class UserService extends Observable {
    /** Repository-ul userilor. */
    private final RepoInterface<Integer, User> userRepo;
    /** Repository-ul prieteniilor pentru a sterge si prietenii. */
    private final RepoInterface<Tuple<Integer, Integer>, Friendship> friendshipRepo;

    /**
     * @param userRepo repository-ul userilor
     * @param friendshipRepo repository-ul prieteniilor
     */
    public UserService(RepoInterface<Integer, User> userRepo,
                           RepoInterface<Tuple<Integer, Integer>, Friendship> friendshipRepo) {
        this.userRepo = userRepo;
        this.friendshipRepo = friendshipRepo;
    }

    /**
     * Generează id-ul următorului user: cel mai mare id existent + 1,
     * sau 1001 dacă nu există niciun user (validatorul cere id > 1000).
     *
     * @return noul id
     */
    private int nextId() {
        // the database computes the max id; no list with all the users
        if (userRepo instanceof UserPageRepository dbuserepo)
            return dbuserepo.maxId() + 1;

        //! BEFORE (kept for MEMORY / FILE repositories)
        int max = userRepo
                .findAll()
                .stream()
                .mapToInt(Entity::getId) //!transformă fiecare user în id-ul lui. Stream-ul era de User, devine de Integer: 1001, 1002, 1005. Entity::getId e referința de tipul 3 (metodă de instanță a unui obiect oarecare), echivalentul lui u -> u.getId().
                .filter(u -> u >= 1000)
                .max()
                .orElse(1000);
        return max + 1;
    }

    /**
     * Creează și adaugă un user nou, cu id generat automat.
     * Username-ul trebuie să fie unic în rețea, iar datele
     * trebuie să treacă de validator (aplicat de repository la save).
     *
     * @param username   numele de utilizator (unic)
     * @param email      adresa de email (trebuie să conțină '@')
     * @param first_name prenumele (nevid)
     * @param last_name  numele de familie (nevid)
     * @throws ValidationException dacă username-ul există deja sau dacă datele sunt invalide
     */
    public void addUser(String username, String email, String first_name, String last_name) {
        //fixed TO DO findall
        if (userRepo instanceof UserPageRepository dbuserepo) {
            if (dbuserepo.usernameTaken(username, -1))
                throw new ValidationException("Username-ul este deja folosit!");
        }else{
            userRepo.findAll()
                    .stream()
                    .filter(existing -> existing.getUsername().equals(username))
                    .forEach(existing -> {
                        throw new ValidationException("Username-ul este deja folosit!");
                    });
        }

        User u = new User(username, email, first_name, last_name);
        //# validarea se face direct in in-memory repository
        u.setId(nextId());
        userRepo.save(u);
        notifyObservers();
    }

    /**
     * Updates the data of an existing user. The username must stay unique.
     *
     * @param id         id of the user to update
     * @param username   the new username
     * @param email      the new email
     * @param first_name the new first name
     * @param last_name  the new last name
     * @throws ValidationException if the user does not exist, the username is taken by another user
     *                             or the new data is invalid
     * @throws RepositoryException if the update fails in the repository
     */
    public void updateUser(int id, String username, String email, String first_name, String last_name) {
        findUserOrThrow(id);
        //fixed TO DO findall
        boolean usernameTaken;
        if (userRepo instanceof UserPageRepository dbuserepo) {
            usernameTaken = dbuserepo.usernameTaken(username, id);
        }
        else {
            usernameTaken = userRepo.findAll().stream()
                    .anyMatch(existing -> existing.getUsername().equals(username) && existing.getId() != id);
        }
        if (usernameTaken)
            throw new ValidationException("Username-ul este deja folosit!");

        User u = new User(username, email, first_name, last_name);
        u.setId(id);
        if (userRepo.update(u) != null)
            throw new RepositoryException("Userul " + id + " nu a putut fi modificat");
        notifyObservers();
    }

    /**
     * Propaga findAll si pentru straturile mai jos de repo
     * @return Lista de utilizatori din repo
     */
    public List<User> findAll() {
        return userRepo.findAll();
    }

//? SCHIMBARE
//? private void findUserOrThrow(int id) {
//        Optional.ofNullable(userRepo.findOne(id)) fara ofNullable
//                .orElseThrow(() -> new ValidationException("Userul " + id + " nu exista"));
//    }
    private User findUserOrThrow(int id) {
        return userRepo.findOne(id) //?fara ofNullable
                .orElseThrow(() -> new ValidationException("Userul " + id + " nu exista"));
    }

    /**
     * Returneaza utilizatorii ordonati dupa nume
     *
     * @return o lista noua cu utilizatori ordonati
     */
    public List<User> getAllSortedByName() {
        return userRepo.findAll().stream()
                .sorted(Comparator.comparing(User::getLast_name)
                        .thenComparing(User::getFirst_name))
                .collect(Collectors.toList());
    }

    /**
     * Șterge userul cu id-ul dat, împreună cu toate prieteniile lui.
     *
     * @param id id-ul userului de șters
     * @throws ValidationException dacă nu există niciun user cu acest id
     */
    public void deleteUser(int id) {
        findUserOrThrow(id);
        //nici nu mai e nevoie de o lista separata in memorie
        //fixed TO DO findall pentru ca se face deja on delete cascade
//        friendshipRepo.findAll()
//                .stream()
//                .filter(f -> f.getIdUser1() == id || f.getIdUser2() == id)
//                .map(Entity::getId)
//                .forEach(friendshipRepo::delete);

        userRepo.delete(id);
        notifyObservers();
    }

    /**
     * Finds a user by id.
     *
     * @param id the id of the user
     * @return the user
     * @throws ValidationException if there is no user with this id
     */
    public User findById(int id) {
        return findUserOrThrow(id);
    }

    /**
     * Finds a user by username. The search is done by the database.
     *
     * @param username the username to look for
     * @return the user
     * @throws ValidationException if no user has this username
     * @throws UnsupportedOperationException if the repository is not a database repository
     */
    public User findByUsername(String username) {
        if (!(userRepo instanceof UserPageRepository dbRepo))
            throw new UnsupportedOperationException("Search by username is available only for DATABASE repositories");
        return dbRepo.findByUsername(username)
                .orElseThrow(() -> new ValidationException("Nu exista userul " + username + "!"));
    }

    /**
     * Returns one page of users. Works only with a database repository.
     *
     * @param pageable page number (zero-based) and page size
     * @return the users on the requested page and the total number of users
     * @throws UnsupportedOperationException if the repository does not support paging
     * @throws IllegalArgumentException if pageable is null
     */
    public Page<User> getUsersPage(Pageable pageable) {
        if (pageable == null) throw new IllegalArgumentException("pageable must not be null");
        if (!(userRepo instanceof PageRepository<Integer, User> pageRepo))
            throw new UnsupportedOperationException("Paging is available only for DATABASE repositories");
        return pageRepo.findAllOnPage(pageable);
    }
}