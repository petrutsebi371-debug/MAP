package ui;

import domain.CriteriiUtilizator;
import domain.Utilizator;
import domain.validators.ValidationException;
import repository.RepositoryException;
import service.ComunitatiService;
import service.PrietenieService;
import service.ServiceException;
import service.UtilizatorService;
import util.paging.Page;
import util.paging.Pageable;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Console-based user interface supporting paginated navigation for users and friendships.
 */
public class ConsoleUI {
    private final UtilizatorService userService;
    private final PrietenieService friendshipService;
    private final ComunitatiService communityService;
    private final int pageSize;
    private final Scanner scanner;

    /**
     * Constructs the console UI with the required services and configured page size.
     *
     * @param userService       the service managing users
     * @param friendshipService the service managing friendships
     * @param communityService  the service analyzing network communities
     * @param pageSize          the default number of elements displayed per page
     */
    public ConsoleUI(UtilizatorService userService,
                     PrietenieService friendshipService,
                     ComunitatiService communityService,
                     int pageSize) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.communityService = communityService;
        this.pageSize = pageSize;
        this.scanner = new Scanner(System.in);
    }

    /**
     * Starts the interactive console menu loop.
     */
    public void start() {
        boolean running = true;
        while (running) {
            printMenu();
            System.out.print("Alege o optiune: ");
            String option = scanner.nextLine().trim();

            try {
                switch (option) {
                    case "1":
                        addUser();
                        break;
                    case "2":
                        removeUser();
                        break;
                    case "3":
                        addFriendship();
                        break;
                    case "4":
                        removeFriendship();
                        break;
                    case "5":
                        showUsersPaginated();
                        break;
                    case "6":
                        showUserFriendsPaginated();
                        break;
                    case "7":
                        showNumberOfCommunities();
                        break;
                    case "8":
                        showMostSociableCommunity();
                        break;
                    case "9":
                        filterUsersMenu();
                        break;
                    case "0":
                        System.out.println("La revedere!");
                        running = false;
                        break;
                    default:
                        System.out.println("Optiune invalida!");
                }
            } catch (ValidationException | ServiceException | RepositoryException | IllegalArgumentException e) {
                System.out.println("Eroare: " + e.getMessage());
            }
            System.out.println();
        }
    }

    private void printMenu() {
        System.out.println("=== RETEA DE SOCIALIZARE ===");
        System.out.println("1. Adauga Utilizator");
        System.out.println("2. Sterge Utilizator");
        System.out.println("3. Adauga Prieten");
        System.out.println("4. Sterge Prieten");
        System.out.println("5. Afiseaza utilizatorii (paginat)");
        System.out.println("6. Afiseaza prietenii unui utilizator (paginat)");
        System.out.println("7. Numarul de comunitati (componente conexe)");
        System.out.println("8. Cea mai sociabila comunitate");
        System.out.println("9. Filtreaza utilizatori (Predicate / Lambda)");
        System.out.println("0. Iesire");
    }

    private Long readLong(String prompt) {
        System.out.print(prompt);
        try {
            return Long.parseLong(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ID-ul trebuie sa fie un numar valid!");
        }
    }

    private void addUser() {
        System.out.print("Prenume: ");
        String firstName = scanner.nextLine();
        System.out.print("Nume: ");
        String lastName = scanner.nextLine();
        Utilizator added = userService.addUser(firstName, lastName);
        System.out.println("Utilizator adaugat cu succes! ID generat: " + added.getId());
    }

    private void removeUser() {
        Long id = readLong("ID utilizator de sters: ");
        friendshipService.removeAllFriendshipsOfUser(id);
        userService.removeUser(id);
        System.out.println("Utilizator si prieteniile sale au fost sterse cu succes!");
    }

    private void addFriendship() {
        Long id1 = readLong("ID primul utilizator: ");
        Long id2 = readLong("ID al doilea utilizator: ");
        friendshipService.addFriendship(id1, id2);
        System.out.println("Prietenie adaugata cu succes!");
    }

    private void removeFriendship() {
        Long id1 = readLong("ID primul utilizator: ");
        Long id2 = readLong("ID al doilea utilizator: ");
        friendshipService.removeFriendship(id1, id2);
        System.out.println("Prietenie stearsa cu succes!");
    }

    /**
     * Displays all users in a paginated interactive view with forward and backward navigation.
     */
    private void showUsersPaginated() {
        navigatePages("Lista Utilizatori", userService::findAllOnPage);
    }

    /**
     * Prompts for a user ID and displays that user's friends in a paginated interactive view.
     */
    private void showUserFriendsPaginated() {
        Long userId = readLong("ID utilizator: ");
        navigatePages("Prietenii utilizatorului " + userId,
                pageable -> friendshipService.findFriendsOnPage(userId, pageable));
    }

    /**
     * Handles interactive page navigation (next, previous, jump to page) for any paginated query,
     * stopping at the first and last available pages.
     *
     * @param title       the header title displayed above each page
     * @param pageFetcher function retrieving a {@link Page} for a given {@link Pageable}
     */
    private void navigatePages(String title, Function<Pageable, Page<Utilizator>> pageFetcher) {
        int currentPage = 0;

        while (true) {
            Page<Utilizator> page = pageFetcher.apply(new Pageable(currentPage, pageSize));
            int totalElements = page.getTotalNumberOfElements();
            int totalPages = (int) Math.ceil((double) totalElements / pageSize);

            List<Utilizator> items = new ArrayList<>();
            page.getElementsOnPage().forEach(items::add);

            int displayedPage = totalPages == 0 ? 0 : currentPage + 1;
            System.out.println("\n--- " + title + " (Pagina " + displayedPage + " din " + totalPages
                    + " | Total: " + totalElements + ") ---");

            if (items.isEmpty()) {
                System.out.println("Nu exista elemente pe aceasta pagina.");
            } else {
                items.forEach(System.out::println);
            }

            System.out.println("[n] Inainte | [p] Inapoi | [g] Mergi la pagina | [0] Iesire");
            System.out.print("Comanda navigare: ");
            String cmd = scanner.nextLine().trim().toLowerCase();

            switch (cmd) {
                case "n":
                    if (currentPage + 1 < totalPages) {
                        currentPage++;
                    } else {
                        System.out.println("Esti deja pe ultima pagina!");
                    }
                    break;
                case "p":
                    if (currentPage > 0) {
                        currentPage--;
                    } else {
                        System.out.println("Esti deja pe prima pagina!");
                    }
                    break;
                case "g":
                    if (totalPages == 0) {
                        System.out.println("Nu exista pagini disponibile!");
                        break;
                    }
                    System.out.print("Numarul paginii (1.." + totalPages + "): ");
                    try {
                        int targetPage = Integer.parseInt(scanner.nextLine().trim());
                        if (targetPage < 1 || targetPage > totalPages) {
                            System.out.println("Eroare: Pagina trebuie sa fie intre 1 si " + totalPages + "!");
                        } else {
                            currentPage = targetPage - 1;
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("Eroare: Introdu un numar valid de pagina!");
                    }
                    break;
                case "0":
                    return;
                default:
                    System.out.println("Comanda invalida!");
            }
        }
    }

    private void showNumberOfCommunities() {
        int count = communityService.getNumberOfCommunities();
        System.out.println("Numarul de comunitati din retea este: " + count);
    }

    private void showMostSociableCommunity() {
        List<Utilizator> community = communityService.getMostSociableCommunity();
        if (community.isEmpty()) {
            System.out.println("Reteaua este goala.");
        } else {
            System.out.println("Cea mai sociabila comunitate este formata din:");
            community.forEach(System.out::println);
        }
    }

    private void filterUsersMenu() {
        System.out.println("--- Filtrare Utilizatori ---");
        System.out.println("1. Utilizatori fara prieteni");
        System.out.println("2. Utilizatori cu cel putin un prieten si nume care incepe cu un prefix");
        System.out.print("Alege filtrul: ");
        String choice = scanner.nextLine().trim();

        Predicate<Utilizator> criteria;
        if ("1".equals(choice)) {
            criteria = CriteriiUtilizator::faraPrieteni;
        } else if ("2".equals(choice)) {
            System.out.print("Introdu prefixul numelui de familie: ");
            String prefix = scanner.nextLine().trim();
            criteria = Predicate.not(CriteriiUtilizator::faraPrieteni)
                    .and(CriteriiUtilizator.numeIncepeCu(prefix));
        } else {
            System.out.println("Filtru invalid!");
            return;
        }

        List<Utilizator> filtered = userService.findUsersByCriteria(criteria);
        if (filtered.isEmpty()) {
            System.out.println("Niciun utilizator nu corespunde criteriului.");
        } else {
            filtered.forEach(System.out::println);
        }
    }
}