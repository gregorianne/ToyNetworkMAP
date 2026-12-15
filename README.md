### Concepte folosite - NiceBook<br/>

# LAB 1 & LAB 2<br/>

## SOLID

**1. Single Responsibility:** <br/>
o clasă = o responsabilitate.
User, Friendship: doar datele unui utilizator / ale unei prietenii.
UserRepository, FriendshipRepository (orice persistenta ar fi): se ocupa doar de felul specific de citire/scriere al datelor in memorie/fisier/db

**2. Open/Closed** <br/>
= codul se extinde, nu se modifică.<br/>
O entitate nouă (ex. Message) înseamnă clase noi (Message, MessageRepository, MessageService, MessageValidator), fără să modificăm cele existente.
Un Validator mai strict nu l-ar modifica pe cel vechi.

**3. Liskov Substitution:** <br/>
orice copil poate fi folosit în locul părintelui.
User și Friendship extind Entity<ID> și respectă contractul ei (au id, getId/setId), deci pot fi folosite oriunde se utilizeaza un Entity.
Orice implementare de Validator<User> poate înlocui UserValidator în UserService, iar service-ul funcționează la fel.

**4. Interface Segregation:** <br/> nu obligăm o clasă să implementeze ce nu folosește.
Fiecare mostenitor nu are functii pe care nu le foloseste.

**5. Dependency Inversion:** <br/> ne bazăm pe abstracții, nu pe clase concrete.
UserService și FriendshipService lucrează cu Validator<T> (interfața), nu cu UserValidator direct. Implementarea concretă e aleasă în Main.
Service foloseste obiecte generice cu interfata RepoInterface, nu repo-uri specifice (UserFileRepository, etc)<br/>

## ȘABLOANE

- **Strategy Pattern:** <br/>Validator<T> este strategia, UserValidator și FriendshipValidator sunt variantele.
  Service-ul primește strategia prin constructor și apelează validator.validate(...), fără să știe cum se validează. Schimbarea regulilor înseamnă schimbarea unei singure linii în Main.

- **Dependency Injection:** <br/>service-urile nu își creează dependențele cu new, le primesc prin constructor. Există un singur (de ex) UserRepository și un singur FriendshipRepository, create în Main și date tuturor service-urilor. Așa toate văd aceleași date (un user adăugat în UserService e vizibil imediat în FriendshipService).

- **Repository:** <br/>separă accesul la date de logica aplicației. Dacă se schimbă formatul de stocare, se modifică doar repository-ul.

- **Arhitectură pe straturi:** <br/> UI -> Service -> Repository -> Domain. Dependențele merg într-o singură direcție, nu există dependențe circulare. Repository-urile nu se cunosc între ele, iar coordonarea (ex. ștergerea unui user șterge și prieteniile lui) se face în service.

# LAB 3 <br/>

- **Factory:** <br/>Fabrica de Repo este singura clasa care stie in ce fel se face persistenta datelor si decide bazat pe datele din config.properties.
  <br/>Putem adauga un numar nelimitat de tipuri in enumeratia noastra, fara sa modificam nimic in utilizarea lor in Service/main
- am mutat **validarea in repo:** <br/>
  _decizie:_ forma unei entitati se valideaza in repository, in InMemoryRepository, la save si la update. Validatorul este primit prin constructor si pasat de RepositoryFactory.
  (regulile care depind de mai multe repo-uri raman in service -  de ex sa nu fie o prietenie noua intre acelasi utilizator si el insusi)<br/>
  _justificare:_ enuntul cere "datele incarcate din fisier trec prin validator", iar incarcarea se face in AbstractFileRepository, inainte sa existe vreun service. Daca am valida si in service, am valida de doua ori aceleasi date.
- cerinta spune ca UI prinde erorile si le afiseaza, dar a trebuit sa aruncam unele exceptii incepand cu repo
  <br/> _justificare:_ Incarcarea (loadData) ruleaza in constructorul repository-ului, adica inainte sa existe interactiune cu UI-ul.
  <br/>Pentru exceptia care arata linia corupta pe care o ignoram la citirea din fisier, a trebuit sa putem continua rularea cu celelalte linii corecte.
  <br/>Repository-ul este singurul loc care stie numarul liniei in momentul citirii, deci este singurul in masura sa dea un mesaj util.
  <br/>Enuntul accepta explicit aceasta varianta ("linia este raportata (numarul liniei si motivul) si ignorata").
  sugestie: scrierea acestora intr-un fisier LOG care nu se afiseaza si in consola

# LAB 4:
## sapt 6:<br/>

- **nu mai sunt for-loops** decat la manevrare efectiva de indici folositi in algoritmi elementari pe grafuri / bactracking si recursie in Netwrok Service
- Am adaugat **UserCriteria** (functii pt predicatele lui findAll din repo) si am testat scurt in main (inclusiv concatenare cu and)
- **Validator este acum FunctionalInterface**, am putut comasa mai multe validatorare cu andThen (default din Validator)
- **Am pastrat AbstractFileRepository**, cu UserFile/FriendshipFileRepository care implementeaza doar conversia linie <-> entitate
  _justificare:_ <br/> --cod scurt si usor de citit, cu nume si documentatie proprie, tratarea erorilor / exception chaining este mai clar
  <br/>-- codul fiecarei subclase este unic (SRP)
  <br/>-- codul pentru Function e demonstrat in RepositoryFactory<br/>
- chiar daca se specifica adunarea rezultatelor cu collector, am urmat recomandarea din IDE de a transforma direct in ".toList" simplu unde era posibil.<br/>
- Am inlocuit BufferedWriter cu **Path**<br/>
- Sortările folosesc **Comparator.comparing** - implementat in user service
- Am scurtat mult functiile din Network Service folosind stream-uri
- OPTIONAL:
  - Repository ramane cu null (findOne, save, update, delete). Optional se foloseste in service: Optional.ofNullable(repo.findOne(id)), plus rezultatele (pt operatii din viitor, neimplementate inca) max/min/findFirst, extrase cu orElseThrow/orElse/ifPresent.
  - Optional e un tip de retur, daca vrem sau nu ca cevav sa fie null putem decide la nivelul de logica de bussiness (diverse aplicatii ar avea diverse logici), deci reflectam asta doar in service pentru simplitatea structurii repo
  - Modificarea interfetei ar fi atins toate repository-urile, scheletele DB si Javadoc-ul, pentru un castig mic.

# LAB5:
## Săptămâna 8

- Adăugarea bazei de date PostgreSQL pentru stocarea utilizatorilor și a prieteniilor.
- Crearea tabelelor `users` și `friendships`, cu chei primare și chei străine.
- Adăugarea constrângerii `CHECK (id1 < id2)` pentru prietenii.
- Ștergerea automată a prieteniilor unui utilizator la ștergerea acestuia (`ON DELETE CASCADE`).
- Implementarea repository-urilor JDBC pentru operațiile CRUD.
- Generarea automată a ID-urilor utilizatorilor de către baza de date.
- Configurarea tipului de repository prin `config.properties` (`DATABASE`, `FILE`, `MEMORY`).
- Tratarea erorilor SQL prin `RepositoryException` și afișarea mesajelor corespunzătoare în UI.

# LAB6:
## Săptămâna 9
- Adaugat clasele Page, Pageable, PageRepository:
  - Page: Efectiv o pagina: continte elementele de pe acea pagina si cate sunt in TOTAL
  - Pageable: Atributele unei pagini: numarul ei si cate elemente sunt pe o singura pagina (pagination metadata (page number and page size))
  - PageRepository: adauga functia de gasire a elementelor pe o anumita pagina. primeste un obiect Pageable si returneaza un Page
  - Am modificat Service si UI pentru a acomoda navigareape pagini

# LAB7:
## Săptămâna 10
- **JavaFX:** UI-ul de consolă a fost înlocuit cu o interfață grafică.
  - pluginul `org.openjfx.javafxplugin` în `build.gradle.kts`, cu modulele `javafx.controls` și `javafx.fxml`
  - `module-info.java` configurat ca în demogui (`opens controller to javafx.fxml`, `opens Domain to javafx.base`)
  - ferestrele sunt în fișiere `.fxml` (`users-view.fxml`, `edit-user-view.fxml`)
- **MVC si Observer:**
  - `StartApplication` construiește repository-urile prin `RepositoryFactory`, apoi service-urile, și le dă controller-ului prin setter (`setServices`)
  - controllerele apelează doar service-ul, nu conțin SQL
  - `UserService`, `FriendshipService` și `CererePrietenieService` extind `Observable`; `UserController` implementează `Observer` și reîncarcă `ObservableList`-urile la fiecare modificare
  - Service-urile sunt Observable, controller-ul e Observer. Controller-ul se abonează la fiecare service în setServices. Când un service modifică date, apelează notifyObservers(), care cheamă update() pe controller, iar acesta reîncarcă ObservableList-urile. Service-ul nu știe nimic de fereastră.
- **CRUD utilizatori în GUI:**
  - fereastra principală afișează utilizatorii într-un `TableView`, pe pagini („Pagina x din y”)
  - Adaugă / Modifică deschid o fereastră modală separată (`EditUserController`), care primește utilizatorul selectat (`null` la adăugare), ca `EditMessageTaskController`
  - Șterge cere confirmare (`MessageAlert.showConfirmation`)
  - metodă nouă `UserService.updateUser`, care păstrează unicitatea username-ului
  - tabelul și numărul de pagini se actualizează automat prin Observer
- **Cereri de prietenie:**
  - entitatea `CererePrietenie(id, from, to, status, date)`, cu status din enum-ul `FriendRequestStatus` (`PENDING`, `APPROVED`, `REJECTED`)
  - tabela `friend_requests` (script în `sql/friend_requests.sql`): id generat, `from_id` / `to_id` chei străine către `users(id)` cu `ON DELETE CASCADE`
  - `CererePrietenieDbRepository` (JDBC), creat prin `RepositoryFactory`
  - reguli în `CererePrietenieService`: nu se trimite cerere către sine, către un prieten existent sau când există deja o cerere `PENDING` între cei doi (în orice sens); doar destinatarul răspunde, o singură dată; la `APPROVED` se salvează prietenia
  - în GUI: utilizatorul selectat în tabel este utilizatorul curent; se afișează prietenii lui (paginat) și cererile primite, cu butoane Accept / Decline
- **Tratarea excepțiilor:** `ValidationException`, `RepositoryException` și `IllegalArgumentException` sunt prinse în controllere și afișate cu `MessageAlert`, fără stack trace, fără catch gol și fără `catch (Exception e)`.

# LAB 8
## Săptămâna 12
- **Date mari** (500k useri, 5.5M prietenii, 1M cereri, `sql/seed.sql`): `findAll()` + filtrare în Java înlocuite cu interogări SQL țintite (`existsPendingBetween`, `findReceivedBy`, `usernameTaken`, `maxId`, `findByIds`); ștergerea prieteniilor la ștergerea unui user o face `ON DELETE CASCADE`.
- **Observer:** `FriendshipService` notifică și el; `respond()` salvează prietenia prin `FriendshipService`.
- **Stream pe repository** (seminar): `RepoInterface.stream()`. Construit din `findAll()`, deci folosit doar pe MEMORY/FILE, nu pe tabelele mari.
- **RaportService** (creat în `StartApplication`), rezultate ca record-uri în `Domain.rapoarte`, nu `Map`-uri:
  - R1 istoric pe perioadă (`IstoricItem`), R2 top N (`UserStat`), R3 sugestii (`Sugestie`), R4 cereri pe status (`StatusStat`) și prietenii pe luni (`LunaStat`)
  - SQL aduce doar datele din jurul userului curent, stream-urile fac calculul (`filter`, `groupingBy`, `counting`, `sorted`, `toList`)
  - _decizie R2:_ numărarea pe 5.5M prietenii se face în SQL (`GROUP BY`, `LIMIT`); încărcarea lor în memorie pentru `groupingBy` ar contrazice cerința cu datele mari
  - record-urile stau în `Domain`: sunt date ale domeniului folosite de repository, service și GUI; un repository nu poate depinde de stratul de deasupra lui
- **GUI:** fereastra Rapoarte (butonul „Rapoarte”): `TabPane`, `DatePicker`, `Spinner`, `PieChart`, `BarChart`; perioadă invalidă / raport gol → `MessageAlert`.
- **Teste:** JUnit + Mockito pentru `CererePrietenieService`, cu repository-uri mock, fără DB (8 teste). Rulare: `./gradlew cleanTest test`.
- `UserDbRepository.save` pune pe entitate id-ul generat de DB (`RETURNING id`). 