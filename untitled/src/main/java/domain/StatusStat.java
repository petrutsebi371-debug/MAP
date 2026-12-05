package domain;

/**
 * Aggregates the number of friend requests for a specific {@link StatusCerere}.
 *
 * @param status the request status
 * @param numar  the count of requests having this status
 */
public record StatusStat(StatusCerere status, long numar) {
}