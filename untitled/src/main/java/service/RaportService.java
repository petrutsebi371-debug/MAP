package service;

import domain.CererePrietenie;
import domain.Entity;
import domain.IstoricItem;
import domain.LunaStat;
import domain.Prietenie;
import domain.StatisticiRaport;
import domain.StatusCerere;
import domain.StatusStat;
import domain.SugestiePrietenie;
import domain.UserStat;
import domain.Utilizator;
import repository.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Service providing on-demand analytical reports computed exclusively using Java Streams.
 */
public class RaportService {
    private final Repository<Long, Utilizator> userRepository;
    private final Repository<Long, Prietenie> friendshipRepository;
    private final Repository<Long, CererePrietenie> requestRepository;

    /**
     * Constructs the report service with the required repositories.
     *
     * @param userRepository       the repository for users
     * @param friendshipRepository the repository for friendships
     * @param requestRepository    the repository for friend requests
     */
    public RaportService(Repository<Long, Utilizator> userRepository,
                         Repository<Long, Prietenie> friendshipRepository,
                         Repository<Long, CererePrietenie> requestRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        this.requestRepository = requestRepository;
    }

    private Stream<Utilizator> userStream() {
        return StreamSupport.stream(userRepository.findAll().spliterator(), false);
    }

    private Stream<Prietenie> friendshipStream() {
        return StreamSupport.stream(friendshipRepository.findAll().spliterator(), false);
    }

    private Stream<CererePrietenie> requestStream() {
        return StreamSupport.stream(requestRepository.findAll().spliterator(), false);
    }

    /**
     * Loads all friendships once and groups them into a map of user ID to set of friend IDs.
     *
     * @return a map associating each user ID with the set of their friends' IDs
     */
    private Map<Long, Set<Long>> buildFriendsAdjacencyMap() {
        return friendshipStream()
                .flatMap(p -> Stream.of(
                        Map.entry(p.getIdUser1(), p.getIdUser2()),
                        Map.entry(p.getIdUser2(), p.getIdUser1())
                ))
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toSet())
                ));
    }

    /**
     * R1: Retrieves all friendships created and friend requests sent or received by the given user
     * within the specified inclusive date interval, sorted chronologically.
     *
     * @param userId   the ID of the target user
     * @param fromDate the start date (inclusive)
     * @param toDate   the end date (inclusive)
     * @return a chronologically sorted list of {@link IstoricItem} entries
     * @throws IllegalArgumentException if any parameter is null or {@code fromDate} is after {@code toDate}
     */
    public List<IstoricItem> getIstoricPerioada(Long userId, LocalDate fromDate, LocalDate toDate) {
        if (userId == null) {
            throw new IllegalArgumentException("Selecteaza mai intai utilizatorul curent!");
        }
        if (fromDate == null || toDate == null) {
            throw new IllegalArgumentException("Ambele date (De la si Pana la) sunt obligatorii!");
        }
        if (fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("Data de inceput nu poate fi dupa data de sfarsit!");
        }

        LocalDateTime start = fromDate.atStartOfDay();
        LocalDateTime end = toDate.atTime(LocalTime.MAX);

        Map<Long, Utilizator> usersById = userStream()
                .collect(Collectors.toMap(Entity::getId, Function.identity()));

        Stream<IstoricItem> friendshipsHistory = friendshipStream()
                .filter(p -> Objects.equals(p.getIdUser1(), userId) || Objects.equals(p.getIdUser2(), userId))
                .filter(p -> p.getDate() != null && !p.getDate().isBefore(start) && !p.getDate().isAfter(end))
                .map(p -> {
                    Long otherId = Objects.equals(p.getIdUser1(), userId) ? p.getIdUser2() : p.getIdUser1();
                    Utilizator other = usersById.get(otherId);
                    String partnerName = other != null
                            ? other.getFirstName() + " " + other.getLastName()
                            : "Utilizator #" + otherId;
                    return new IstoricItem(p.getDate(), "Prietenie creata", partnerName, "ACTIVA");
                });

        Stream<IstoricItem> requestsHistory = requestStream()
                .filter(req -> Objects.equals(req.getFrom().getId(), userId) || Objects.equals(req.getTo().getId(), userId))
                .filter(req -> req.getDate() != null && !req.getDate().isBefore(start) && !req.getDate().isAfter(end))
                .map(req -> {
                    boolean sentByCurrent = Objects.equals(req.getFrom().getId(), userId);
                    Utilizator partner = sentByCurrent ? req.getTo() : req.getFrom();
                    String type = sentByCurrent ? "Cerere trimisa" : "Cerere primita";
                    String partnerName = partner.getFirstName() + " " + partner.getLastName();
                    return new IstoricItem(req.getDate(), type, partnerName, req.getStatus().name());
                });

        return Stream.concat(friendshipsHistory, requestsHistory)
                .sorted(Comparator.comparing(IstoricItem::date))
                .collect(Collectors.toList());
    }

    /**
     * R2: Computes the top {@code n} users ranked by friend count descending,
     * breaking ties alphabetically by last name and then first name.
     *
     * @param n the maximum number of users to return; must be positive
     * @return a ranked list of {@link UserStat} records
     * @throws IllegalArgumentException if {@code n <= 0}
     */
    public List<UserStat> getTopNUtilizatori(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("Numarul N trebuie sa fie strict pozitiv!");
        }

        Map<Long, Set<Long>> friendsMap = buildFriendsAdjacencyMap();

        return userStream()
                .map(u -> new UserStat(u, friendsMap.getOrDefault(u.getId(), Set.of()).size()))
                .sorted(Comparator.comparingLong(UserStat::nrPrieteni).reversed()
                        .thenComparing(stat -> stat.user().getLastName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(stat -> stat.user().getFirstName(), String.CASE_INSENSITIVE_ORDER))
                .limit(n)
                .collect(Collectors.toList());
    }

    /**
     * R3: Suggests friends-of-friends for the given user who are not already direct friends,
     * ordered descending by the number of mutual friends.
     *
     * @param userId the ID of the current user
     * @return a ranked list of {@link SugestiePrietenie} records
     * @throws IllegalArgumentException if {@code userId} is null
     */
    public List<SugestiePrietenie> getSugestiiPrietenie(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("Selecteaza mai intai utilizatorul curent!");
        }

        Map<Long, Utilizator> usersById = userStream()
                .collect(Collectors.toMap(Entity::getId, Function.identity()));
        Map<Long, Set<Long>> friendsMap = buildFriendsAdjacencyMap();

        Set<Long> directFriends = friendsMap.getOrDefault(userId, Set.of());

        Map<Long, Long> mutualFriendCounts = directFriends.stream()
                .flatMap(friendId -> friendsMap.getOrDefault(friendId, Set.of()).stream())
                .filter(candidateId -> !Objects.equals(candidateId, userId) && !directFriends.contains(candidateId))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        return mutualFriendCounts.entrySet().stream()
                .filter(entry -> usersById.containsKey(entry.getKey()))
                .map(entry -> new SugestiePrietenie(usersById.get(entry.getKey()), entry.getValue()))
                .sorted(Comparator.comparingLong(SugestiePrietenie::prieteniComuni).reversed()
                        .thenComparing(s -> s.user().getLastName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(s -> s.user().getFirstName(), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * R4: Computes overall statistics for friend requests grouped by {@link StatusCerere}
     * and new friendships grouped by calendar month.
     *
     * @return a {@link StatisticiRaport} record containing both statistical breakdowns
     */
    public StatisticiRaport getStatistici() {
        Map<StatusCerere, Long> countsByStatus = requestStream()
                .collect(Collectors.groupingBy(CererePrietenie::getStatus, Collectors.counting()));

        List<StatusStat> statusStats = Arrays.stream(StatusCerere.values())
                .map(status -> new StatusStat(status, countsByStatus.getOrDefault(status, 0L)))
                .collect(Collectors.toList());

        Map<YearMonth, Long> countsByMonth = friendshipStream()
                .filter(p -> p.getDate() != null)
                .collect(Collectors.groupingBy(p -> YearMonth.from(p.getDate()), Collectors.counting()));

        List<LunaStat> monthlyStats = countsByMonth.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new LunaStat(entry.getKey().toString(), entry.getValue()))
                .collect(Collectors.toList());

        return new StatisticiRaport(statusStats, monthlyStats);
    }
}