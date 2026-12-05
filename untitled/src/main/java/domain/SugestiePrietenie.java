package domain;

/**
 * Represents a friend-of-a-friend recommendation together with the mutual friend count.
 *
 * @param user           the suggested {@link Utilizator}
 * @param prieteniComuni the number of mutual friends shared with the current user
 */
public record SugestiePrietenie(Utilizator user, long prieteniComuni) {
}