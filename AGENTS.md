# AGENTS.md — wytyczne dla agenta AI (rozwój aplikacji Android)

Ten plik opisuje zasady, których agent ma przestrzegać podczas pisania i utrzymywania
kodu tej aplikacji Android. Celem jest kod zgodny z aktualnymi (2026) rekomendacjami
Google, testowalny i bezpieczny.

## 1. Język i podstawy
- **Kotlin** jako jedyny język (Google oficjalnie rekomenduje Kotlin, nie Javę, dla
  nowych projektów). Nie mieszać z Javą bez wyraźnego powodu.
- Włączony **null safety** — unikać `!!`, obsługiwać nullowalność jawnie (`?:`, `let`,
  `sealed class` dla wyników).
- Używać `data class` dla modeli, `sealed interface`/`sealed class` dla stanów UI i
  wyników operacji (np. `Result<T>`, `UiState`).

## 2. Architektura
- Stosować **warstwową architekturę** rekomendowaną przez Android Developers:
  **UI layer → Domain layer (opcjonalnie) → Data layer**.
- Wzorzec **MVVM**: `ViewModel` trzyma i udostępnia stan UI, nie zawiera referencji do
  Context/Activity/View.
- **Jednokierunkowy przepływ danych (UDF)**: stan spływa w dół (ViewModel → UI),
  zdarzenia spływają w górę (UI → ViewModel). Nie mutować stanu bezpośrednio z UI.
- **Single source of truth**: dane produktu/profilu mają jedno źródło prawdy (zwykle
  baza lokalna Room), a sieć tylko je aktualizuje.
- Repository pattern w warstwie danych — ViewModel nigdy nie woła bezpośrednio API ani
  DAO, tylko przez Repository.
- Dependency Injection przez **Hilt** — brak ręcznego tworzenia zależności w
  konstruktorach Activity/ViewModel.

## 3. UI — Jetpack Compose
- Compose to domyślny toolkit UI dla nowych ekranów (nie XML/View system, chyba że
  istnieje wyraźny powód integracji z istniejącym kodem).
- **Single-Activity architecture** z nawigacją Compose-to-Compose (Navigation Compose)
  — to standard 2026, nie budować wielu Activity dla kolejnych ekranów.
- Zbieranie stanu w sposób świadomy cyklu życia:
  ```kotlin
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  ```
  Nie używać `collectAsState()` bez `WithLifecycle` w kontekście produkcyjnym — może
  zbierać dane w tle, gdy UI nie jest widoczne (marnowanie zasobów, wycieki).
- Komponenty Composable mają być **stateless tam, gdzie to możliwe** ("state hoisting")
  — stan podnoszony do rodzica/ViewModel, żeby komponent był reużywalny i testowalny.
- Unikać ciężkiej logiki biznesowej wewnątrz `@Composable` — tylko renderowanie i
  proste mapowanie stanu.

## 4. Sieć i dane
- **Kotlinx Serialization** jako domyślny wybór do parsowania JSON w nowych projektach
  (natywne wsparcie dla Kotlin Multiplatform, rekomendowane nad Gson/Moshi dla nowego
  kodu). Gson/Moshi akceptowalne tylko przy integracji z istniejącym kodem.
- Retrofit + OkHttp do komunikacji HTTP. Zawsze:
  - jawna obsługa błędów sieci (brak internetu, timeout, 4xx/5xx) — nigdy nie łykać
    wyjątków w cichym `catch {}`,
  - timeouty ustawione jawnie, nie poleganie na domyślnych,
  - logowanie requestów tylko w buildzie debug (nigdy nie logować danych wrażliwych
    w release).
- **Room** do trwałego cache'u lokalnego. Migracje bazy pisane jawnie — nigdy
  `fallbackToDestructiveMigration()` w kodzie produkcyjnym bez świadomej decyzji.
- Coroutines + Flow do operacji asynchronicznych. Unikać `GlobalScope` — używać
  `viewModelScope`, `lifecycleScope` lub własnego, zarządzanego `CoroutineScope`.

## 5. Uprawnienia i prywatność
- Prosić o uprawnienia (kamera, internet nie wymaga runtime permission) dokładnie w
  momencie, gdy są potrzebne — nie przy starcie aplikacji "na zapas".
- Jeśli używany jest wariant ML Kit Code Scanner API (Google Play Services), sprawdzić
  czy faktycznie eliminuje potrzebę `CAMERA` permission w manifeście — jeśli tak,
  wykorzystać to, bo upraszcza UX i redukuje powierzchnię zaufania.
- Nie zbierać ani nie wysyłać żadnych danych użytkownika (profil alergii, historia
  skanów) na zewnętrzne serwery bez jawnej zgody i jawnego uzasadnienia w kodzie —
  domyślnie dane mają zostać lokalnie (Room).
- Żadnych twardo zakodowanych kluczy API, sekretów czy tokenów w repozytorium — używać
  `local.properties` / zmiennych środowiskowych wykluczonych z gita.

## 6. Jakość kodu i testy
- Logika biznesowa (use case'y, silnik reguł, mapowanie danych) ma być pokryta testami
  jednostkowymi (JUnit + Turbine dla Flow, MockK do mockowania).
- ViewModel testowany niezależnie od Androida (bez potrzeby emulatora) — trzymać logikę
  z dala od klas frameworkowych Androida tam, gdzie to możliwe.
- Nazewnictwo pakietów i klas zgodne z konwencją: `feature/warstwa` (np.
  `scanner/ui`, `scanner/data`) zamiast płaskiego podziału tylko po warstwie.
- Każda nowa funkcja: krótki opis w komentarzu/PR, nie zostawiać martwego kodu ani
  zakomentowanych fragmentów w commitach.
- Używać `ktlint` lub `detekt` do spójnego stylu kodu, jeśli skonfigurowane w projekcie.

## 7. Wydajność i odporność
- Operacje sieciowe/dyskowe zawsze poza głównym wątkiem (Dispatchers.IO), UI-owe na
  Dispatchers.Main — nie blokować wątku głównego.
- Obsługa trybu offline: aplikacja ma pokazywać dane z cache i jasno komunikować, że są
  potencjalnie nieaktualne, zamiast crashować lub pokazywać pusty ekran.
- Obsługa konfiguracji (rotacja ekranu, zmiana rozmiaru okna na foldable/tablet) —
  stan musi przetrwać rekonfigurację (ViewModel + `rememberSaveable` tam gdzie trzeba).
- Nie robić ciężkich operacji (parsowanie dużych JSON-ów, dekodowanie obrazów) na
  głównym wątku ani w `@Composable` bez `remember`/`LaunchedEffect`.

## 8. Czego agent ma unikać
- Scrapowania serwisów, które tego zabraniają w regulaminie (ryzyko prawne — traktować
  jak twardy blocker, nie jak szczegół implementacyjny).
- Zgadywania/fabrykowania danych, gdy źródło ich nie dostarcza (np. status bezpieczeństwa
  produktu) — zawsze jawny stan "brak danych".
- Wprowadzania nowych zależności (biblioteki) bez uzasadnienia — sprawdzić, czy
  funkcjonalność nie jest już pokryta przez istniejący stack (Jetpack, Kotlin stdlib).
- Tworzenia wielu Activity zamiast ekranów Compose w ramach jednej Activity.
- Używania `LiveData` w nowym kodzie — `StateFlow`/`Flow` to obecny standard dla
  Compose; `LiveData` tylko przy integracji ze starszym kodem View-based.

## 9. Przed każdym PR / commitem (checklist agenta)
- [ ] Kod kompiluje się bez ostrzeżeń krytycznych
- [ ] Nowa logika biznesowa ma testy jednostkowe
- [ ] Brak twardo zakodowanych sekretów/kluczy
- [ ] Obsłużone stany błędu i brak danych (nie tylko "happy path")
- [ ] Stan UI przetrwa rotację ekranu
- [ ] Brak nieużywanego/zakomentowanego kodu
- [ ] Zmiany zgodne z warstwową architekturą (UI nie woła bezpośrednio sieci/bazy)
