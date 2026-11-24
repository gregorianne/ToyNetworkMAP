package UI;

import Domain.User;
import Service.FriendshipService;
import Service.NetworkService;
import Service.UserService;
import VE.RepositoryException;
import VE.ValidationException;
import util.paging.Page;
import util.paging.Pageable;

import java.util.List;
import java.util.Scanner;
import java.util.function.Function;

/**
 * Interfața în consolă a aplicației. Afișează un meniu, citește datele
 * de la tastatură și apelează service-urile. Nu conține logică de business:
 * doar prinde excepțiile și afișează mesajele de eroare.
 */
public class UI {
    /** Service-ul pentru useri. */
    private final UserService userService;
    /** Service-ul pentru prietenii. */
    private final FriendshipService friendshipService;
    /** Service-ul pentru analiza rețelei. */
    private final NetworkService networkService;
    /** Citirea de la tastatură. */
    private final Scanner in = new Scanner(System.in);

    private final int pageSize;
    /**
     * @param u        service-ul userilor
     * @param f        service-ul prieteniilor
     * @param n        service-ul rețelei
     * @param pageSize
     */
    public UI(UserService u, FriendshipService f, NetworkService n, int pageSize) {
        this.userService = u;
        this.friendshipService = f;
        this.networkService = n;
        this.pageSize = pageSize;
    }

    /**
     * Meniu
      */
    private void printMenu() {
        System.out.println("\n===== NiceBook =====");
        System.out.println("u. Afiseaza useri");
        System.out.println("p. Afiseaza prietenii");
        System.out.println("1. Adaugă user");
        System.out.println("2. Șterge user");
        System.out.println("3. Adaugă prietenie");
        System.out.println("4. Șterge prietenie");
        System.out.println("5. Număr comunități");
        System.out.println("6. Cea mai mare comunitate");
        System.out.println("7. Useri pe pagini");
        System.out.println("8. Prietenii unui user pe pagini");
        System.out.println("0. Ieșire");
        System.out.print("Alege: ");
    }

    /**
     * Afișează un mesaj și citește o linie de la tastatură.
     *
     * @param str eticheta afișată înaintea câmpului
     * @return textul introdus, fără spații la capete
     */
    private String readString(String str) {
        System.out.print(str + ": ");
        return in.nextLine().trim();
    }

    /**
     * Afișează un mesaj și citește un număr întreg.
     *
     * @param str eticheta afișată înaintea câmpului
     * @return numărul introdus
     * @throws  ValidationException dacă textul introdus nu este un număr întreg
     */
    private int readInt(String str) {
        try {
            return Integer.parseInt(readString(str));
        } catch (NumberFormatException e) {
            throw new ValidationException("Nu se poate converti in integer!");
        }
    }

    /**
     * Afiseaza utilizatorii ordonati alfabetic dupa nume si prenume
     */
    public void showUsers(){
//        userService.findAll().forEach(System.out::println);
        userService.getAllSortedByName().forEach(System.out::println);
    }

    /**
     * Afiseaza prieteniile
     */
    public void showFriendships(){
        friendshipService.getFriendshipsDisplay().forEach(System.out::println);
    }

    /**
     * Rulează meniul în bucla
     * Erorile sunt prinse aici, astfel încât programul nu se oprește
     * După operațiile 1-4 reușite se afișează o confirmare
     */
    public void run() {
        while (true) {
            printMenu();
            String option = in.nextLine().trim();

            try {
                switch (option) {
                    case "u" -> showUsers();
                    case "p" -> showFriendships();
                    case "1" -> addUser();
                    case "2" -> userService.deleteUser(readInt("Id user"));
                    case "3" -> friendshipService.addFriendship(
                            readInt("Id primul user"), readInt("Id al doilea user"));
                    case "4" -> friendshipService.deleteFriendship(
                            readInt("Id primul user"), readInt("Id al doilea user"));
                    case "5" -> System.out.println("Număr comunități: "
                            + networkService.numberOfCommunities());
                    case "6" -> showBiggestCommunity();
                    case "7" -> showUsersPaged();
                    case "8" -> showFriendsPaged();
                    case "0" -> {
                        System.out.println("La revedere!");
                        System.out.flush();
                        return;
                    }
                    default -> System.out.println("Opțiune invalidă.");
                }
                if (option.equals("1") || option.equals("2") || option.equals("3") || option.equals("4"))
                    System.out.println("Operație reușită.");
            }
            catch (RepositoryException e) {
                System.out.println("(REPOSITORY) Eroare: " + e.getMessage());
            }
            catch (ValidationException e) {
                System.out.println("(VALIDARE) Eroare: " + e.getMessage());
            }
            catch (NumberFormatException e) {
                System.out.println("(INPUT) Trebuie introdus un număr întreg.");
            }
            catch (RuntimeException e) {
                System.out.println("(RUNTIME) Eroare: " + e.getMessage());
            }
        }
    }

    /**
     * Citește câmpurile unui user (id, username, email, prenume, nume)
     * și îl adaugă prin service.
     *
     * @throws ValidationException dacă datele sunt invalide sau userul există deja
     * @throws NumberFormatException dacă id-ul nu este un număr
     */
    private void addUser() {
        String username = readString("Username");
        String email = readString("Email");
        String firstName = readString("Prenume");
        String lastName = readString("Nume");
        userService.addUser(username, email, firstName, lastName);
    }

    /** Afișează username-urile membrilor celei mai sociabile comunități. */
    private void showBiggestCommunity() {
        List<User> community = networkService.mostSociableCommunity();
        System.out.println("Cea mai sociabilă comunitate:");
        //!Referinte la metode
        community.stream().map(u -> " - " + u.getUsername()).forEach(System.out::println);
//#In loc de
//        for (User u : community) {
//            System.out.println(" - " + u.getUsername());
//        }
    }

    /**
     * Generic pager: shows pages and handles next / previous navigation.
     *
     * @param title  header shown above each page
     * @param loader function that loads the requested page
     */
    private void browse(String title, Function<Pageable, Page<User>> loader) {
        System.out.print("\033[H\033[2J");
        System.out.flush();
        int paginaCurenta = 0;
        while (true) {
            Page<User> result = loader.apply(new Pageable(paginaCurenta, pageSize)); //elementele paginii + totalul din tabelă
            int nrTotalElemente = result.getTotalNumberOfElements();
            int nrTotalPaginiAfisate = Math.max(1, (nrTotalElemente + pageSize - 1) / pageSize); //nr nrTotalElemente de pagini accesibile

            if (paginaCurenta > nrTotalPaginiAfisate - 1) {
                paginaCurenta = nrTotalPaginiAfisate - 1;
                continue;
            }

            System.out.println("--- " + title + " ---");
            if (nrTotalElemente == 0) System.out.println("(nicio intrare)");
            result.getElementsOnPage().forEach(System.out::println);
            System.out.println("Pagina " + (paginaCurenta + 1) + " din " + nrTotalPaginiAfisate);
            System.out.print("[n]ext / [p]rev / [q]uit: ");

            String cmd = in.nextLine().trim().toLowerCase();
            switch (cmd) {
                case "n" -> { if (paginaCurenta < nrTotalPaginiAfisate - 1) paginaCurenta++; else System.out.println("Ultima pagina."); }
                case "p" -> { if (paginaCurenta > 0) paginaCurenta--; else System.out.println("Prima pagina."); }
                case "q" -> { return; }
                default -> System.out.println("Comanda necunoscuta.");
            }
        }
    }

    /** Shows all users, page by page. */
    private void showUsersPaged() {
        browse("Utilizatori", userService::getUsersPage);
    }

    /** Asks for a user id and shows that user's friends, page by page. */
    private void showFriendsPaged() {
        int id = readInt("Id user");
        browse("Prietenii userului " + id, p -> friendshipService.getFriendsPage(id, p));
    }
}