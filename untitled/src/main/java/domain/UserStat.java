package domain;

/**
 * Holds a user and their total number of friends.
 *
 * @param user       the {@link Utilizator}
 * @param nrPrieteni the total number of friends of the user
 */
public record UserStat(Utilizator user, long nrPrieteni) {
}