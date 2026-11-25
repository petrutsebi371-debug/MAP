package repository;

import domain.Entity;
import util.paging.Page;
import util.paging.Pageable;

/**
 * Extension of {@link Repository} supporting paginated retrieval of entities.
 *
 * @param <ID> the type of the entity identifier
 * @param <E>  the type of entities managed by the repository
 */
public interface PagingRepository<ID, E extends Entity<ID>> extends Repository<ID, E> {

    /**
     * Retrieves a page of entities according to the given pagination parameters.
     *
     * @param pageable the pagination parameters (page number and page size); must not be null
     * @return a {@link Page} containing the elements on the requested page and the total count
     * @throws IllegalArgumentException if {@code pageable} is null
     */
    Page<E> findAllOnPage(Pageable pageable);
}