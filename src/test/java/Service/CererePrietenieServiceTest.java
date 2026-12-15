package Service;

import Domain.CererePrietenie;
import Domain.FriendRequestStatus;
import Domain.Friendship;
import Domain.Tuple;
import Domain.User;
import Repositories.CererePrietenieRepository;
import Repositories.RepoInterface;
import VE.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link CererePrietenieService}. The repositories are Mockito mocks,
 * so the tests do not touch the database.
 */
class CererePrietenieServiceTest {
    private static final int ANA = 1001;
    private static final int BOB = 1002;

    @Mock
    private CererePrietenieRepository requestRepo;
    @Mock
    private RepoInterface<Tuple<Integer, Integer>, Friendship> friendshipRepo;
    @Mock
    private RepoInterface<Integer, User> userRepo;

    private AutoCloseable mocks;
    private CererePrietenieService service;

    /**
     * Creates fresh mocks and the service before every test.
     * Users ana (1001) and bob (1002) exist and are not friends.
     */
    @BeforeEach
    void setUp() {
        mocks = MockitoAnnotations.openMocks(this);
        // a real FriendshipService over the mocked repository, so we can verify friendshipRepo.save
        service = new CererePrietenieService(requestRepo, new FriendshipService(friendshipRepo, userRepo), userRepo);

        when(userRepo.findOne(ANA)).thenReturn(Optional.of(user(ANA, "ana")));
        when(userRepo.findOne(BOB)).thenReturn(Optional.of(user(BOB, "bob")));
        // the mocked repositories answer "not found" / "success" unless a test says otherwise
        when(friendshipRepo.findOne(any())).thenReturn(Optional.empty());
    }

    /**
     * Releases the mocks created in {@link #setUp()}.
     *
     * @throws Exception if the mocks cannot be closed
     */
    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    /**
     * A user cannot send a friend request to themselves:
     * a ValidationException is thrown and nothing is saved.
     */
    @Test
    void sendRequestToSelfThrows() {
        assertThrows(ValidationException.class, () -> service.sendRequest(ANA, ANA));
        verify(requestRepo, never()).save(any());
    }

    /**
     * A request cannot be sent when a PENDING request already exists between the two users
     * (the repository answers existsPendingBetween with true): a ValidationException is thrown
     * and nothing is saved.
     */
    @Test
    void sendRequestWhenPendingExistsThrows() {
        when(requestRepo.existsPendingBetween(ANA, BOB)).thenReturn(true);

        assertThrows(ValidationException.class, () -> service.sendRequest(ANA, BOB));
        verify(requestRepo, never()).save(any());
    }

    /**
     * A request cannot be sent to a user who is already a friend
     * (the friendship repository finds the friendship): a ValidationException is thrown
     * and nothing is saved.
     */
    @Test
    void sendRequestToFriendThrows() {
        when(friendshipRepo.findOne(Friendship.normalize(ANA, BOB)))
                .thenReturn(Optional.of(new Friendship(ANA, BOB)));

        assertThrows(ValidationException.class, () -> service.sendRequest(ANA, BOB));
        verify(requestRepo, never()).save(any());
    }

    /**
     * A valid request is saved once, with the right sender and receiver and status PENDING
     * (checked with an ArgumentCaptor).
     */
    @Test
    void sendRequestSavesPendingRequest() {
        when(requestRepo.existsPendingBetween(ANA, BOB)).thenReturn(false);

        service.sendRequest(ANA, BOB);

        ArgumentCaptor<CererePrietenie> saved = ArgumentCaptor.forClass(CererePrietenie.class);
        verify(requestRepo).save(saved.capture());
        assertEquals(ANA, saved.getValue().getFrom());
        assertEquals(BOB, saved.getValue().getTo());
        assertEquals(FriendRequestStatus.PENDING, saved.getValue().getStatus());
    }

    /**
     * Accepting a PENDING request changes its status to APPROVED, saves the friendship
     * and updates the request in the repository.
     */
    @Test
    void acceptSetsApprovedAndSavesFriendship() {
        CererePrietenie request = pendingRequest();
        when(requestRepo.findOne(1L)).thenReturn(Optional.of(request));

        service.respond(1L, BOB, true);

        assertEquals(FriendRequestStatus.APPROVED, request.getStatus());
        verify(friendshipRepo).save(any(Friendship.class));
        verify(requestRepo).update(request);
    }

    /**
     * Rejecting a PENDING request changes its status to REJECTED, updates the request
     * and never saves a friendship.
     */
    @Test
    void rejectSetsRejectedAndDoesNotSaveFriendship() {
        CererePrietenie request = pendingRequest();
        when(requestRepo.findOne(1L)).thenReturn(Optional.of(request));

        service.respond(1L, BOB, false);

        assertEquals(FriendRequestStatus.REJECTED, request.getStatus());
        verify(friendshipRepo, never()).save(any());
        verify(requestRepo).update(request);
    }

    /**
     * Only the receiver can answer a request: when the sender tries, a ValidationException
     * is thrown, no friendship is saved and the request is not updated.
     */
    @Test
    void onlyReceiverCanRespond() {
        when(requestRepo.findOne(1L)).thenReturn(Optional.of(pendingRequest()));

        assertThrows(ValidationException.class, () -> service.respond(1L, ANA, true));
        verify(friendshipRepo, never()).save(any());
        verify(requestRepo, never()).update(any());
    }

    /**
     * A request that was already answered (REJECTED) cannot be answered again:
     * a ValidationException is thrown and no friendship is saved.
     */
    @Test
    void answeredRequestCannotBeAnsweredAgain() {
        CererePrietenie request = pendingRequest();
        request.setStatus(FriendRequestStatus.REJECTED);
        when(requestRepo.findOne(1L)).thenReturn(Optional.of(request));

        assertThrows(ValidationException.class, () -> service.respond(1L, BOB, true));
        verify(friendshipRepo, never()).save(any());
    }

    /**
     * Builds a PENDING request with id 1, from ana to bob.
     *
     * @return the request
     */
    private static CererePrietenie pendingRequest() {
        CererePrietenie request = new CererePrietenie(ANA, BOB, FriendRequestStatus.PENDING, LocalDateTime.now());
        request.setId(1L);
        return request;
    }

    /**
     * Builds a user with the given id and username.
     *
     * @param id       id of the user
     * @param username username of the user
     * @return the user
     */
    private static User user(int id, String username) {
        User u = new User(username, username + "@mail.com", "Prenume", "Nume");
        u.setId(id);
        return u;
    }
}
