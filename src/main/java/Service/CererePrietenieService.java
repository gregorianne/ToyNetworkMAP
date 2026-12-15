package Service;

import Domain.CererePrietenie;
import Domain.FriendRequestStatus;
import Domain.User;
import Repositories.CererePrietenieRepository;
import Repositories.RepoInterface;
import VE.ValidationException;
import util.observer.Observable;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Business rules for friend requests. Observers are notified after every change.
 */
public class CererePrietenieService extends Observable {
    //! BEFORE
    //private final RepoInterface<Long, CererePrietenie> requestRepo;
    private final CererePrietenieRepository requestRepo;
    private final FriendshipService friendshipService;
    private final RepoInterface<Integer, User> userRepo;

    /**
     * @param requestRepo    repository of friend requests
     * @param friendshipService service that saves the friendships and notifies its observers
     * @param userRepo       repository of users
     */
    //! BEFORE
    //public CererePrietenieService(RepoInterface<Long, CererePrietenie> requestRepo,
    public CererePrietenieService(CererePrietenieRepository requestRepo,
                                  FriendshipService friendshipService,
                                  RepoInterface<Integer, User> userRepo) {
        this.requestRepo = requestRepo;
        this.friendshipService = friendshipService;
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
        if (friendshipService.areFriends(from, to))
            throw new ValidationException("Sunteti deja prieteni!");
        //fixed TO DO findall
//        boolean pendingExistsOld = requestRepo.findAll().stream()
//                .filter(r -> r.getStatus() == FriendRequestStatus.PENDING)
//                .anyMatch(r -> (r.getFrom().equals(from) && r.getTo().equals(to))
//                        || (r.getFrom().equals(to) && r.getTo().equals(from)));
        //new here
        boolean pendingExists = requestRepo.existsPendingBetween(from,to);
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

        // goes through FriendshipService, so the friendship observers are notified too
        if (approve && !friendshipService.areFriends(request.getFrom(), request.getTo()))
            friendshipService.addFriendship(request.getFrom(), request.getTo());
        request.setStatus(approve ? FriendRequestStatus.APPROVED : FriendRequestStatus.REJECTED);
        requestRepo.update(request);
        notifyObservers();
    }

    /**
     * @param userId id of the receiver
     * @return all requests received by the user, with any status
     */
    public List<CererePrietenie> getReceivedRequests(Integer userId) {
        //! BEFORE
        //return requestRepo.findAll().stream()
        //        .filter(r -> r.getTo().equals(userId))
        //        .toList();
        // the database filters with WHERE to_id = ?
        return requestRepo.findReceivedBy(userId);
    }

    private void requireUser(Integer id) {
        if (userRepo.findOne(id).isEmpty())
            throw new ValidationException("Userul " + id + " nu exista");
    }
}
