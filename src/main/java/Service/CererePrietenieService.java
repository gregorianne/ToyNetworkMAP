package Service;

import Domain.CererePrietenie;
import Domain.FriendRequestStatus;
import Domain.Friendship;
import Domain.Tuple;
import Domain.User;
import Repositories.RepoInterface;
import VE.ValidationException;
import util.observer.Observable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Business rules for friend requests. Observers are notified after every change.
 */
public class CererePrietenieService extends Observable {
    private final RepoInterface<Long, CererePrietenie> requestRepo;
    private final RepoInterface<Tuple<Integer, Integer>, Friendship> friendshipRepo;
    private final RepoInterface<Integer, User> userRepo;

    /**
     * @param requestRepo    repository of friend requests
     * @param friendshipRepo repository of friendships
     * @param userRepo       repository of users
     */
    public CererePrietenieService(RepoInterface<Long, CererePrietenie> requestRepo,
                                  RepoInterface<Tuple<Integer, Integer>, Friendship> friendshipRepo,
                                  RepoInterface<Integer, User> userRepo) {
        this.requestRepo = requestRepo;
        this.friendshipRepo = friendshipRepo;
        this.userRepo = userRepo;
    }

    /**
     * Sends a friend request.
     *
     * @param from id of the sender
     * @param to   id of the receiver
     * @throws ValidationException if a user does not exist, the two ids are equal, the users are
     *                             already friends or a pending request exists between them
     */
    public void sendRequest(Integer from, Integer to) {
        requireUser(from);
        requireUser(to);
        if (from.equals(to))
            throw new ValidationException("Nu poti trimite o cerere catre tine!");
        if (friendshipRepo.findOne(Friendship.normalize(from, to)).isPresent())
            throw new ValidationException("Sunteti deja prieteni!");
        //TODO findall
        boolean pendingExists = requestRepo.findAll().stream()
                .filter(r -> r.getStatus() == FriendRequestStatus.PENDING)
                .anyMatch(r -> (r.getFrom().equals(from) && r.getTo().equals(to))
                        || (r.getFrom().equals(to) && r.getTo().equals(from)));
        if (pendingExists)
            throw new ValidationException("Exista deja o cerere in asteptare intre cei doi!");

        requestRepo.save(new CererePrietenie(from, to, FriendRequestStatus.PENDING, LocalDateTime.now()));
        notifyObservers();
    }

    /**
     * Answers a pending request. An approved request creates the friendship.
     *
     * @param requestId id of the request
     * @param userId    id of the user who answers; must be the receiver
     * @param approve   true to approve, false to reject
     * @throws ValidationException if the request does not exist, the user is not the receiver
     *                             or the request was already answered
     */
    public void respond(Long requestId, Integer userId, boolean approve) {
        CererePrietenie request = requestRepo.findOne(requestId)
                .orElseThrow(() -> new ValidationException("Cererea nu exista!"));
        if (!request.getTo().equals(userId))
            throw new ValidationException("Doar destinatarul poate raspunde!");
        if (request.getStatus() != FriendRequestStatus.PENDING)
            throw new ValidationException("La cerere s-a raspuns deja!");

        if (approve && friendshipRepo.findOne(Friendship.normalize(request.getFrom(), request.getTo())).isEmpty())
            friendshipRepo.save(new Friendship(request.getFrom(), request.getTo()));
        request.setStatus(approve ? FriendRequestStatus.APPROVED : FriendRequestStatus.REJECTED);
        requestRepo.update(request);
        notifyObservers();
    }

    /**
     * @param userId id of the receiver
     * @return all requests received by the user, with any status
     */
    public List<CererePrietenie> getReceivedRequests(Integer userId) {
        //TODO findall
        return requestRepo.findAll().stream()
                .filter(r -> r.getTo().equals(userId))
                .toList();
    }

    private void requireUser(Integer id) {
        if (userRepo.findOne(id).isEmpty())
            throw new ValidationException("Userul " + id + " nu exista");
    }
}
