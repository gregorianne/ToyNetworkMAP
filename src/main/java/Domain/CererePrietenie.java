package Domain;

import java.time.LocalDateTime;

/**
 * A friend request sent by one user to another.
 */
public class CererePrietenie extends Entity<Long> {
    private final Integer from;
    private final Integer to;
    private final LocalDateTime date;
    private FriendRequestStatus status;

    /**
     * @param from   id of the sender
     * @param to     id of the receiver
     * @param status current status
     * @param date   moment when the request was sent
     */
    public CererePrietenie(Integer from, Integer to, FriendRequestStatus status, LocalDateTime date) {
        this.from = from;
        this.to = to;
        this.status = status;
        this.date = date;
    }

    /** @return id of the sender */
    public Integer getFrom() { return from; }

    /** @return id of the receiver */
    public Integer getTo() { return to; }

    /** @return current status */
    public FriendRequestStatus getStatus() { return status; }

    /** @return moment when the request was sent */
    public LocalDateTime getDate() { return date; }

    /** @param status the new status */
    public void setStatus(FriendRequestStatus status) { this.status = status; }
}
