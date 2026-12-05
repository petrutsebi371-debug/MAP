package domain;

import java.time.LocalDateTime;

/**
 * Represents a chronological activity entry (friendship or friend request) within a date interval.
 *
 * @param date     the timestamp of the event
 * @param tip      the event type (e.g., created friendship, sent request, received request)
 * @param partener the other user involved in the activity
 * @param status   the status of the friendship or request
 */
public record IstoricItem(LocalDateTime date, String tip, String partener, String status) {
}