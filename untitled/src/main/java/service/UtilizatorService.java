package service;

import domain.Utilizator;
import repository.PagingRepository;
import repository.Repository;
import util.paging.Page;
import util.paging.Pageable;
import utils.observer.ChangeEventType;
import utils.observer.EntityChangeEvent;
import utils.observer.Observable;
import utils.observer.Observer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Service managing user CRUD operations, pagination, and observer notifications.
 */
public class UtilizatorService implements Observable<EntityChangeEvent<Utilizator>> {
    private final Repository<Long, Utilizator> userRepository;
    private final List<Observer<EntityChangeEvent<Utilizator>>> observers = new ArrayList<>();

    /**
     * Initializes the user service.
     *
     * @param userRepository the repository managing user entities
     */
    public UtilizatorService(Repository<Long, Utilizator> userRepository) {
        this.userRepository = userRepository;
    }

    private Stream<Utilizator> userStream() {
        return StreamSupport.stream(userRepository.findAll().spliterator(), false);
    }

    /**
     * Adds a new user to the network and notifies registered observers.
     *
     * @param firstName the user's first name
     * @param lastName  the user's last name
     * @return the newly created user with its generated ID
     * @throws ServiceException if a user with the generated ID already exists
     */
    public Utilizator addUser(String firstName, String lastName) {
        Utilizator user = new Utilizator(firstName, lastName);
        Optional.ofNullable(userRepository.save(user))
                .ifPresent(existing -> {
                    throw new ServiceException("Utilizatorul exista deja!");
                });
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.ADD, user));
        return user;
    }

    /**
     * Updates an existing user's first and last name and notifies registered observers.
     *
     * @param id        the ID of the user to update
     * @param firstName the new first name
     * @param lastName  the new last name
     * @return the updated user
     * @throws IllegalArgumentException if the user ID does not exist
     */
    public Utilizator updateUser(Long id, String firstName, String lastName) {
        Utilizator oldUser = findOne(id)
                .orElseThrow(() -> new IllegalArgumentException("Utilizatorul nu exista!"));
        Utilizator updatedUser = new Utilizator(firstName, lastName);
        updatedUser.setId(id);

        if (userRepository.update(updatedUser) != null) {
            throw new IllegalArgumentException("Nu s-a putut actualiza utilizatorul!");
        }
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.UPDATE, updatedUser, oldUser));
        return updatedUser;
    }

    /**
     * Removes a user by ID and notifies registered observers.
     *
     * @param id the ID of the user to remove
     * @return the removed user
     * @throws IllegalArgumentException if the user does not exist
     */
    public Utilizator removeUser(Long id) {
        Utilizator user = findOne(id)
                .orElseThrow(() -> new IllegalArgumentException("Utilizatorul nu exista!"));
        Utilizator deleted = userRepository.delete(user.getId());
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.DELETE, deleted));
        return deleted;
    }

    /**
     * Finds a user by ID.
     *
     * @param id the ID of the user to find
     * @return an {@link Optional} containing the user if found, or empty otherwise
     */
    public Optional<Utilizator> findOne(Long id) {
        return Optional.ofNullable(userRepository.findOne(id));
    }

    /**
     * Returns all users sorted alphabetically by last name and then by first name.
     *
     * @return a sorted list of all users
     */
    public List<Utilizator> getAllUsers() {
        return userStream()
                .sorted(Comparator.comparing(Utilizator::getLastName)
                        .thenComparing(Utilizator::getFirstName))
                .collect(Collectors.toList());
    }

    /**
     * Retrieves a single page of users from the underlying {@link PagingRepository}.
     *
     * @param pageable the pagination parameters (zero-based page number and page size); must not be null
     * @return a {@link Page} containing the users on the requested page and the total number of users
     * @throws IllegalArgumentException if {@code pageable} is null or pagination is not supported
     */
    public Page<Utilizator> findAllOnPage(Pageable pageable) {
        if (pageable == null) {
            throw new IllegalArgumentException("Parametrul pageable nu poate fi null!");
        }
        if (userRepository instanceof PagingRepository<Long, Utilizator> pagingRepo) {
            return pagingRepo.findAllOnPage(pageable);
        }
        throw new IllegalArgumentException("Paginarea este disponibila doar pentru repository.type=DATABASE!");
    }

    /**
     * Finds all users matching the given search predicate.
     *
     * @param filter the predicate used to filter users
     * @return a list of matching users
     */
    public List<Utilizator> findUsersByCriteria(Predicate<Utilizator> filter) {
        return userRepository.findAll(filter);
    }

    @Override
    public void addObserver(Observer<EntityChangeEvent<Utilizator>> observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer<EntityChangeEvent<Utilizator>> observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(EntityChangeEvent<Utilizator> event) {
        observers.forEach(observer -> observer.update(event));
    }
}