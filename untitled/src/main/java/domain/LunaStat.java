package domain;

/**
 * Aggregates the number of new friendships created in a specific year-month.
 *
 * @param luna  the year-month label (e.g., {@code 2026-12})
 * @param numar the count of new friendships created in that month
 */
public record LunaStat(String luna, long numar) {
}