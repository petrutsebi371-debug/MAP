package service;

import domain.Prietenie;
import domain.Utilizator;
import repository.PrietenieDbRepository;
import repository.Repository;
import util.paging.Page;
import util.paging.Pageable;
import utils.observer.ChangeEventType;
import utils.observer.EntityChangeEvent;
import utils.observer.Observable;
import utils.observer.Observer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Service managing friendship relationships between users, pagination, and observer notifications.
 */
public class PrietenieService implements Observable<EntityChangeEvent<Prietenie>> {
    private final Repository<Long, Utilizator> userRepository;
    private final Repository<Long, Prietenie> friendshipRepository;
    private final List<Observer<EntityChangeEvent<Prietenie>>> observers = new ArrayList<>();

    /**
     * Initializes the friendship service and rebuilds in-memory adjacency lists from stored friendships.
     *
     * @param userRepository       the repository managing users
     * @param friendshipRepository the repository managing friendships
     */
    public PrietenieService(Repository<Long, Utilizator> userRepository, Repository<Long, Prietenie> friendshipRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        loadFriendshipsIntoUsers();
    }

    private Stream<Prietenie> friendshipStream() {
        return StreamSupport.stream(friendshipRepository.findAll().spliterator(), false);
    }

    private void loadFriendshipsIntoUsers() {
        friendshipStream().forEach(p -> {
            Optional<Utilizator> u1 = Optional.ofNullable(userRepository.findOne(p.getIdUser1()));
            Optional<Utilizator> u2 = Optional.ofNullable(userRepository.findOne(p.getIdUser2()));
            if (u1.isPresent() && u2.isPresent()) {
                u1.get().addFriend(u2.get());
                u2.get().addFriend(u1.get());
            }
        });
    }

    /**
     * Checks whether two users are currently friends.
     *
     * @param id1 the ID of the first user
     * @param id2 the ID of the second user
     * @return {@code true} if a friendship exists between the two users, {@code false} otherwise
     */
    public boolean areFriends(Long id1, Long id2) {
        if (id1 == null || id2 == null) {
            return false;
        }
        long minId = Math.min(id1, id2);
        long maxId = Math.max(id1, id2);
        return friendshipStream()
                .anyMatch(p -> p.getIdUser1().equals(minId) && p.getIdUser2().equals(maxId));
    }

    /**
     * Creates a bidirectional friendship between two users and notifies observers.
     *
     * @param id1 the ID of the first user
     * @param id2 the ID of the second user
     * @throws IllegalArgumentException if either user does not exist or the friendship already exists
     */
    public void addFriendship(Long id1, Long id2) {
        Utilizator u1 = Optional.ofNullable(userRepository.findOne(id1))
                .orElseThrow(() -> new IllegalArgumentException("Primul utilizator nu exista!"));
        Utilizator u2 = Optional.ofNullable(userRepository.findOne(id2))
                .orElseThrow(() -> new IllegalArgumentException("Al doilea utilizator nu exista!"));

        Prietenie friendship = new Prietenie(id1, id2);
        if (areFriends(id1, id2)) {
            throw new IllegalArgumentException("Prietenia exista deja!");
        }

        friendshipRepository.save(friendship);
        u1.addFriend(u2);
        u2.addFriend(u1);
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.ADD, friendship));
    }

    /**
     * Removes an existing friendship between two users and notifies observers.
     *
     * @param id1 the ID of the first user
     * @param id2 the ID of the second user
     * @throws IllegalArgumentException if the friendship does not exist
     */
    public void removeFriendship(Long id1, Long id2) {
        long minId = Math.min(id1, id2);
        long maxId = Math.max(id1, id2);

        Prietenie toRemove = friendshipStream()
                .filter(p -> p.getIdUser1().equals(minId) && p.getIdUser2().equals(maxId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Prietenia nu exista!"));

        friendshipRepository.delete(toRemove.getId());

        Optional.ofNullable(userRepository.findOne(id1))
                .ifPresent(u1 -> Optional.ofNullable(userRepository.findOne(id2)).ifPresent(u1::removeFriend));
        Optional.ofNullable(userRepository.findOne(id2))
                .ifPresent(u2 -> Optional.ofNullable(userRepository.findOne(id1)).ifPresent(u2::removeFriend));

        notifyObservers(new EntityChangeEvent<>(ChangeEventType.DELETE, toRemove));
    }

    /**
     * Removes all friendships involving the specified user.
     *
     * @param userId the ID of the user whose friendships will be removed
     */
    public void removeAllFriendshipsOfUser(Long userId) {
        List<Prietenie> friendshipsToRemove = friendshipStream()
                .filter(p -> p.getIdUser1().equals(userId) || p.getIdUser2().equals(userId))
                .collect(Collectors.toList());

        friendshipsToRemove.forEach(p -> {
            Long otherId = p.getIdUser1().equals(userId) ? p.getIdUser2() : p.getIdUser1();
            Optional.ofNullable(userRepository.findOne(otherId))
                    .ifPresent(otherUser -> Optional.ofNullable(userRepository.findOne(userId))
                            .ifPresent(otherUser::removeFriend));
            friendshipRepository.delete(p.getId());
            notifyObservers(new EntityChangeEvent<>(ChangeEventType.DELETE, p));
        });
    }

    /**
     * Retrieves a single page of friends for a given user from the database repository.
     *
     * @param userId   the ID of the user whose friends are queried; must not be null
     * @param pageable the pagination parameters (zero-based page number and page size); must not be null
     * @return a {@link Page} of {@link Utilizator} representing the user's friends on the requested page
     * @throws IllegalArgumentException if {@code userId} or {@code pageable} is null, or the user does not exist
     */
    public Page<Utilizator> findFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null) {
            throw new IllegalArgumentException("ID-ul utilizatorului nu poate fi null!");
        }
        if (pageable == null) {
            throw new IllegalArgumentException("Parametrul pageable nu poate fi null!");
        }
        Optional.ofNullable(userRepository.findOne(userId))
                .orElseThrow(() -> new IllegalArgumentException("Utilizatorul cu ID-ul " + userId + " nu exista!"));

        if (friendshipRepository instanceof PrietenieDbRepository dbRepo) {
            return dbRepo.findFriendsOnPage(userId, pageable);
        }
        throw new IllegalArgumentException("Paginarea prietenilor este disponibila doar pentru repository.type=DATABASE!");
    }

    @Override
    public void addObserver(Observer<EntityChangeEvent<Prietenie>> observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer<EntityChangeEvent<Prietenie>> observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(EntityChangeEvent<Prietenie> event) {
        observers.forEach(observer -> observer.update(event));
    }
}