package service;

import domain.Prietenie;
import domain.Utilizator;
import repository.PrietenieDbRepository;
import repository.Repository;
import util.paging.Page;
import util.paging.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Service managing friendship relationships between users using Java 8 Streams, Optional, and pagination.
 */
public class PrietenieService {
    private final Repository<Long, Utilizator> userRepository;
    private final Repository<Long, Prietenie> friendshipRepository;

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
     * Creates a bidirectional friendship between two users.
     *
     * @param id1 the ID of the first user
     * @param id2 the ID of the second user
     * @throws ServiceException if either user does not exist or the friendship already exists
     */
    public void addFriendship(Long id1, Long id2) {
        Utilizator u1 = Optional.ofNullable(userRepository.findOne(id1))
                .orElseThrow(() -> new ServiceException("Primul utilizator nu exista!"));
        Utilizator u2 = Optional.ofNullable(userRepository.findOne(id2))
                .orElseThrow(() -> new ServiceException("Al doilea utilizator nu exista!"));

        Prietenie friendship = new Prietenie(id1, id2);
        boolean alreadyExists = friendshipStream()
                .anyMatch(existing -> existing.getIdUser1().equals(friendship.getIdUser1())
                        && existing.getIdUser2().equals(friendship.getIdUser2()));
        if (alreadyExists) {
            throw new ServiceException("Prietenia exista deja!");
        }

        friendshipRepository.save(friendship);
        u1.addFriend(u2);
        u2.addFriend(u1);
    }

    /**
     * Removes an existing friendship between two users.
     *
     * @param id1 the ID of the first user
     * @param id2 the ID of the second user
     * @throws ServiceException if the friendship does not exist
     */
    public void removeFriendship(Long id1, Long id2) {
        long minId = Math.min(id1, id2);
        long maxId = Math.max(id1, id2);

        Prietenie toRemove = friendshipStream()
                .filter(p -> p.getIdUser1().equals(minId) && p.getIdUser2().equals(maxId))
                .findFirst()
                .orElseThrow(() -> new ServiceException("Prietenia nu exista!"));

        friendshipRepository.delete(toRemove.getId());

        Optional.ofNullable(userRepository.findOne(id1))
                .ifPresent(u1 -> Optional.ofNullable(userRepository.findOne(id2)).ifPresent(u1::removeFriend));
        Optional.ofNullable(userRepository.findOne(id2))
                .ifPresent(u2 -> Optional.ofNullable(userRepository.findOne(id1)).ifPresent(u2::removeFriend));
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
        });
    }

    /**
     * Retrieves a single page of friends for a given user from the database repository.
     *
     * @param userId   the ID of the user whose friends are queried; must not be null
     * @param pageable the pagination parameters (zero-based page number and page size); must not be null
     * @return a {@link Page} of {@link Utilizator} representing the user's friends on the requested page
     * @throws IllegalArgumentException if {@code userId} or {@code pageable} is null
     * @throws ServiceException         if the user does not exist or pagination is not supported
     */
    public Page<Utilizator> findFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null) {
            throw new IllegalArgumentException("ID-ul utilizatorului nu poate fi null!");
        }
        if (pageable == null) {
            throw new IllegalArgumentException("Parametrul pageable nu poate fi null!");
        }
        Optional.ofNullable(userRepository.findOne(userId))
                .orElseThrow(() -> new ServiceException("Utilizatorul cu ID-ul " + userId + " nu exista!"));

        if (friendshipRepository instanceof PrietenieDbRepository dbRepo) {
            return dbRepo.findFriendsOnPage(userId, pageable);
        }
        throw new ServiceException("Paginarea prietenilor este disponibila doar pentru repository.type=DATABASE!");
    }
}