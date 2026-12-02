package service;

import domain.CererePrietenie;
import domain.StatusCerere;
import domain.Utilizator;
import domain.validators.ValidationException;
import repository.Repository;
import utils.observer.ChangeEventType;
import utils.observer.EntityChangeEvent;
import utils.observer.Observable;
import utils.observer.Observer;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Service managing friend request lifecycle, validation rules, and observer notifications.
 */
public class CererePrietenieService implements Observable<EntityChangeEvent<CererePrietenie>> {
    private final Repository<Long, Utilizator> userRepository;
    private final Repository<Long, CererePrietenie> requestRepository;
    private final PrietenieService friendshipService;
    private final List<Observer<EntityChangeEvent<CererePrietenie>>> observers = new ArrayList<>();

    /**
     * Constructs the friend request service.
     *
     * @param userRepository    the repository for users
     * @param requestRepository the repository for friend requests
     * @param friendshipService the service used to create friendships upon approval
     */
    public CererePrietenieService(Repository<Long, Utilizator> userRepository,
                                  Repository<Long, CererePrietenie> requestRepository,
                                  PrietenieService friendshipService) {
        this.userRepository = userRepository;
        this.requestRepository = requestRepository;
        this.friendshipService = friendshipService;
    }

    private Stream<CererePrietenie> requestStream() {
        return StreamSupport.stream(requestRepository.findAll().spliterator(), false);
    }

    /**
     * Sends a new {@link StatusCerere#PENDING} friend request from one user to another.
     * Enforces that users cannot send requests to themselves, to existing friends, or when a
     * pending request already exists between them in either direction.
     *
     * @param fromId the ID of the user sending the request
     * @param toId   the ID of the user receiving the request
     * @return the saved {@link CererePrietenie}
     * @throws IllegalArgumentException if either ID is null or a user does not exist
     * @throws ValidationException      if any business rule for sending friend requests is violated
     */
    public CererePrietenie sendRequest(Long fromId, Long toId) {
        if (fromId == null || toId == null) {
            throw new IllegalArgumentException("Selecteaza atat expeditorul, cat si destinatarul!");
        }
        if (Objects.equals(fromId, toId)) {
            throw new ValidationException("Nu poti trimite o cerere de prietenie catre tine insuti!");
        }

        Utilizator fromUser = Optional.ofNullable(userRepository.findOne(fromId))
                .orElseThrow(() -> new IllegalArgumentException("Utilizatorul expeditor nu exista!"));
        Utilizator toUser = Optional.ofNullable(userRepository.findOne(toId))
                .orElseThrow(() -> new IllegalArgumentException("Utilizatorul destinatar nu exista!"));

        if (friendshipService.areFriends(fromId, toId)) {
            throw new ValidationException("Cei doi utilizatori sunt deja prieteni!");
        }

        boolean hasPendingRequest = requestStream()
                .filter(req -> req.getStatus() == StatusCerere.PENDING)
                .anyMatch(req -> (Objects.equals(req.getFrom().getId(), fromId) && Objects.equals(req.getTo().getId(), toId))
                        || (Objects.equals(req.getFrom().getId(), toId) && Objects.equals(req.getTo().getId(), fromId)));

        if (hasPendingRequest) {
            throw new ValidationException("Exista deja o cerere de prietenie PENDING intre acesti doi utilizatori!");
        }

        CererePrietenie request = new CererePrietenie(fromUser, toUser, StatusCerere.PENDING, LocalDateTime.now());
        requestRepository.save(request);
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.ADD, request));
        return request;
    }

    /**
     * Approves or rejects a pending friend request on behalf of its recipient.
     * Only the recipient may respond, and each request can only be answered once.
     * When approved, a bidirectional friendship is also created.
     *
     * @param requestId   the ID of the friend request
     * @param responderId the ID of the user responding to the request
     * @param approve     {@code true} to approve the request, {@code false} to reject it
     * @throws IllegalArgumentException if any parameter is null or the request does not exist
     * @throws ValidationException      if the responder is not the recipient or the request is not PENDING
     */
    public void respondToRequest(Long requestId, Long responderId, boolean approve) {
        if (requestId == null || responderId == null) {
            throw new IllegalArgumentException("Selecteaza cererea si utilizatorul curent!");
        }

        CererePrietenie request = Optional.ofNullable(requestRepository.findOne(requestId))
                .orElseThrow(() -> new IllegalArgumentException("Cererea de prietenie nu exista!"));

        if (!Objects.equals(request.getTo().getId(), responderId)) {
            throw new ValidationException("Doar destinatarul cererii poate raspunde la aceasta!");
        }

        if (request.getStatus() != StatusCerere.PENDING) {
            throw new ValidationException("Aceasta cerere a primit deja un raspuns (" + request.getStatus() + ")!");
        }

        StatusCerere newStatus = approve ? StatusCerere.APPROVED : StatusCerere.REJECTED;
        request.setStatus(newStatus);
        request.setDate(LocalDateTime.now());

        if (requestRepository.update(request) != null) {
            throw new IllegalArgumentException("Nu s-a putut actualiza statusul cererii!");
        }

        if (approve) {
            friendshipService.addFriendship(request.getFrom().getId(), request.getTo().getId());
        }

        notifyObservers(new EntityChangeEvent<>(ChangeEventType.UPDATE, request));
    }

    /**
     * Returns all friend requests received by the specified user.
     *
     * @param userId the ID of the recipient user
     * @return a list of received {@link CererePrietenie} instances
     */
    public List<CererePrietenie> getReceivedRequests(Long userId) {
        if (userId == null) {
            return List.of();
        }
        return requestStream()
                .filter(req -> Objects.equals(req.getTo().getId(), userId))
                .collect(Collectors.toList());
    }

    @Override
    public void addObserver(Observer<EntityChangeEvent<CererePrietenie>> observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer<EntityChangeEvent<CererePrietenie>> observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(EntityChangeEvent<CererePrietenie> event) {
        observers.forEach(observer -> observer.update(event));
    }
}