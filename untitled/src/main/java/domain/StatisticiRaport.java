package domain;

import java.util.List;

/**
 * Combines request status statistics and monthly friendship statistics into a single report result.
 *
 * @param cereriPeStatus  list of request counts grouped by {@link StatusCerere}
 * @param prieteniiPeLuni list of new friendship counts grouped by month
 */
public record StatisticiRaport(List<StatusStat> cereriPeStatus, List<LunaStat> prieteniiPeLuni) {
}