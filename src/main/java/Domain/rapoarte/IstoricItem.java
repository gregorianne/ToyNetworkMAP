package Domain.rapoarte;

import Domain.FriendRequestStatus;
import Domain.User;

import java.time.LocalDateTime;

/**
 * Report row for R1: one event in the history of the current user.
 *
 * @param data   moment of the event
 * @param tip    kind of event: "Prietenie", "Cerere trimisa" or "Cerere primita"
 * @param cuCine the other user involved
 * @param status status of the request, or null for a friendship
 */
public record IstoricItem(LocalDateTime data, String tip, User cuCine, FriendRequestStatus status) {
}
