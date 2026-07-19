# Archiwalny audyt aplikacji — Allergen & Diet Guard

> Ten dokument opisuje wcześniejszy stan projektu i pozostaje wyłącznie jako historia.
> Aktualna architektura, migracje i polecenia weryfikacyjne znajdują się w `README.md`.
## Zgodność z AGENTS.md

---

## 1. Architektura (warstwy, MVVM, UDF, Repository, Hilt)

### ✅ Co jest dobrze
- **Warstwa UI → Domain → Data** – układ pakietów (`ui/`, `domain/`, `data/`) jest prawidłowy.
- **MVVM** – ViewModele nie trzymają referencji do `Context`/`Activity`. Używają `viewModelScope`.
- **Repository pattern** – ViewModel nigdy nie woła API ani DAO bezpośrednio; zawsze przez Repository.
- **Hilt DI** – `@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel` poprawnie skonfigurowane. Moduły (`DatabaseModule`, `NetworkModule`, `RepositoryModule`) dzielą odpowiedzialności.
- **Single-Activity** z Navigation Compose – ✅ zgodne z wytycznymi 2026.
- **Sealed class/interface** dla stanów UI (`ScannerUiState`, `ResultUiState`) – ✅.
- **data class** dla modeli (`Product`, `UserProfile`, `AnalysisResult`) – ✅.

### 🔴 Problemy znalezione

| # | Plik | Opis | Priorytet | Sugerowana poprawka |
|---|------|------|-----------|---------------------|
| 1 | [ProductRepository.kt](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/main/java/com/example/allergenguard/domain/repository/ProductRepository.kt#L3) | **Domain importuje z Data** — `import com.example.allergenguard.data.repository.Resource`. Klasa `Resource` siedzi w pakiecie `data.repository`, a `domain` nie powinna zależeć od `data`. To łamie zasadę kierunku zależności w Clean Architecture. | 🔴 Krytyczny | Przenieść `Resource<T>` do `domain/model/` lub wydzielić osobny plik `domain/common/Resource.kt`. |
| 2 | [DataRepository.kt](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/main/java/com/example/allergenguard/data/DataRepository.kt) | **Martwy kod** — plik `DataRepository.kt` z interfejsem `DataRepository` i klasą `DefaultDataRepository` jest nieużywany (wygenerowany przez szablon). AGENTS.md: „nie zostawiać martwego kodu". | 🟡 Średni | Usunąć plik. |
| 3 | [ScannerViewModel.kt:55–71](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/main/java/com/example/allergenguard/ui/scanner/ScannerViewModel.kt#L55-L71) | **Martwy kod** — metoda `fetchProductDataForTesting()` nie jest nigdzie wywoływana (zakomentowano ją w `startScan`). Loguje na `Log.d` z tagiem „Etap3Test". AGENTS.md: „brak martwego/zakomentowanego kodu w commitach". | 🟡 Średni | Usunąć metodę `fetchProductDataForTesting()` i niepotrzebne importy. |

---

## 2. Compose i obsługa stanu

### ✅ Co jest dobrze
- **`collectAsStateWithLifecycle()`** — używane we wszystkich ekranach: `ScannerScreen`, `ResultScreen`, `ProfileScreen`. ✅ zgodne z AGENTS.md (nie `collectAsState()`).
- **State hoisting** — `ProfileScreen` i `ScannerScreen` przyjmują lambdy nawigacyjne, stan trzymany w ViewModel.
- **UDF** — zdarzenia lecą w górę (click → ViewModel), stan spływa w dół (`StateFlow` → UI). ✅.

### 🟡 Problemy znalezione

| # | Plik | Opis | Priorytet | Sugerowana poprawka |
|---|------|------|-----------|---------------------|
| 4 | [ScannerScreen.kt:42–46](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/main/java/com/example/allergenguard/ui/scanner/ScannerScreen.kt#L42-L46) | **Unsafe cast w `LaunchedEffect`** — `uiState as ScannerUiState.Success` używa smart-castu wewnątrz `LaunchedEffect(uiState)`, ale sam key `uiState` nie gwarantuje stabilności (nullable race condition przy szybkim skanowaniu). Choć dzisiaj działa, wzorzec jest kruchy. | 🟢 Niski | Użyć `when (val state = uiState)` wewnątrz `LaunchedEffect` i reagować na `is Success` bezpiecznie. |
| 5 | [BarcodeScannerWrapper.kt:16](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/main/java/com/example/allergenguard/ui/scanner/BarcodeScannerWrapper.kt#L16) | **`@param:ApplicationContext` zamiast `@ApplicationContext`** — nietypowa adnotacja; działa, ale standard Hilt to `@ApplicationContext`. | 🟢 Niski | Zmienić na `@ApplicationContext context: Context`. |

---

## 3. Sieć i dane

### ✅ Co jest dobrze
- **Kotlinx Serialization** jako parser JSON – ✅ (zgodnie z AGENTS.md, rekomendowany nad Gson/Moshi).
- **Jawne timeouty OkHttp** (15s connect/read/write) – ✅.
- **Warunkowe logowanie** — `HttpLoggingInterceptor` dodawany tylko w buildzie DEBUG (`BuildConfig.DEBUG`) – ✅.
- **Obsługa błędów sieci** — `ProductRepositoryImpl` łapie `IOException` (brak internetu), `HttpException` (4xx/5xx) i ogólny `Exception` – ✅ (nigdy nie „łyka wyjątków cicho").
- **Room migracje** — `MIGRATION_1_2` napisana jawnie z `ALTER TABLE` – ✅ (brak `fallbackToDestructiveMigration()`).
- **Single source of truth** — lokalna baza Room jest źródłem prawdy, sieć jedynie aktualizuje – ✅.

### 🟡 Problemy znalezione

| # | Plik | Opis | Priorytet | Sugerowana poprawka |
|---|------|------|-----------|---------------------|
| 6 | [ProductDao.kt:14–15](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/main/java/com/example/allergenguard/data/local/ProductDao.kt#L14-L15) | **Brak `suspend` na `insertProduct()`** — funkcja DAO bez `suspend` w Room blokuje wątek wywołującego. W `ProductRepositoryImpl` jest wywoływana z `withContext(Dispatchers.IO)`, więc ryzyko jest ograniczone, ale sam DAO powinien być suspend — to poprawna praktyka. | 🟡 Średni | Dodać `suspend` do `fun insertProduct()`. |
| 7 | [UserProfileDao.kt:14–15](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/main/java/com/example/allergenguard/data/local/UserProfileDao.kt#L14-L15) | **Brak `suspend` na `insertUserProfile()`** — identyczny problem jak #6. | 🟡 Średni | Dodać `suspend`. |
| 8 | [NetworkModule.kt:49](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/main/java/com/example/allergenguard/di/NetworkModule.kt#L49) | **Zahardkodowany Base URL** — `"https://world.openfoodfacts.org/"` jest zahardkodowany w module Hilt. AGENTS.md mówi „brak zahardkodowanych sekretów/kluczy". Open Food Facts URL nie jest sekretem, ale dobrą praktyką jest wyciągnięcie go do `BuildConfig` lub `local.properties`. | 🟢 Niski | Rozważyć wyciągnięcie do `buildConfigField` w `build.gradle.kts`. To nie jest sekret, ale adres API, więc priorytet niski. |
| 9 | [build.gradle.kts:67+92](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/build.gradle.kts#L67) | **Zduplikowana zależność** — `libs.play.services.code.scanner` jest zadeklarowana dwukrotnie (linie 67 i 115). | 🟢 Niski | Usunąć duplikat (linia 67 lub 115). |

---

## 4. Uprawnienia i prywatność

### ✅ Co jest dobrze
- **Brak `<uses-permission android:name="android.permission.CAMERA" />`** w `AndroidManifest.xml` – ✅. ML Kit Code Scanner (GMS) zarządza kamerą sam, więc uprawnienie nie jest wymagane, zgodnie z AGENTS.md.
- **Dane użytkownika trzymane tylko lokalnie** (Room) — profil alergii, historia skanów nigdzie nie są wysyłane na serwer. ✅.
- **Brak zahardkodowanych kluczy API / sekretów** w repozytorium. ✅.
- **Open Food Facts API jest publiczne** — nie wymaga klucza API.

### Brak problemów w tej sekcji. ✅

---

## 5. Testy jednostkowe

### ✅ Co jest dobrze
- Test [AnalyzeProductUseCaseTest.kt](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/test/java/com/example/allergenguard/domain/usecase/AnalyzeProductUseCaseTest.kt) obejmuje 4 scenariusze: DANGER, WARNING, SAFE, UNKNOWN. UseCase jest instancjonowany bez Androida (bez emulatora). ✅.

### 🟡 Problemy znalezione

| # | Plik | Opis | Priorytet | Sugerowana poprawka |
|---|------|------|-----------|---------------------|
| 10 | [AnalyzeProductUseCaseTest.kt](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/test/java/com/example/allergenguard/domain/usecase/AnalyzeProductUseCaseTest.kt) | **Testy nie skompilują się po dodaniu makroskładników** — konstruktory `Product(...)` w testach nie przekazują nowych pól `proteins`, `carbohydrates`, `fats`, `kcal` (dodanych w Etapie 6). Kotlin wymaga ich podania lub nadania wartości domyślnych. | 🔴 Krytyczny | Dodać `proteins = null, carbohydrates = null, fats = null, kcal = null` do każdego tworzenia `Product` w testach, **lub** nadać wartości domyślne w `data class Product(...)`. |
| 11 | Brak pliku | **Brak testu dla scenariusza diety** — `AnalyzeProductUseCase` obsługuje warunki wegańskie/wegetariańskie, ale nie ma na to ani jednego testu. AGENTS.md: „nowa logika biznesowa ma testy". | 🟡 Średni | Dodać test typu `when user is vegan and product has milk allergen, status is DANGER`. |
| 12 | Brak pliku | **Brak testów ViewModel** — AGENTS.md wymaga: „ViewModel testowany niezależnie od Androida". Nie ma testów `ProfileViewModelTest` ani `ResultViewModelTest`. | 🟡 Średni | Dodać testy z MockK/Turbine dla ViewModeli (przynajmniej `ResultViewModel`). |

---

## 6. Czego agent ma unikać — analiza

| Punkt z AGENTS.md | Status | Komentarz |
|--------------------|--------|-----------|
| Scrapowanie zabronionych serwisów | ✅ OK | Open Food Facts ma otwarty API, w pełni legalne |
| Zgadywanie/fabrykowanie danych | ✅ OK | `SafetyStatus.UNKNOWN` jawnie obsługuje brak danych |
| Nowe zależności bez uzasadnienia | ✅ OK | Każda zależność jest potrzebna (Room, Retrofit, Hilt, Coil, ML Kit) |
| Wiele Activity | ✅ OK | Single-Activity + Navigation Compose |
| `LiveData` w nowym kodzie | ✅ OK | Tylko `StateFlow`/`Flow` |
| `GlobalScope` | ✅ OK | Brak użycia |
| Cichy `catch {}` | ⚠️ | `BarcodeScannerWrapper.startScan()` łapie **każdy** `Exception` i zwraca `null`. Nie loguje błędu, co sprawia, że w release nie wiadomo, co poszło nie tak (np. moduł GMS niedostępny). Nie jest to „cichy catch" sensu stricto (wynik `null` powoduje widoczny stan `Idle`), ale brakuje logowania/rozróżnienia błędów. |
| Hardcoded secrets | ✅ OK | Brak |

### Dodatkowe uwagi

| # | Plik | Opis | Priorytet | Sugerowana poprawka |
|---|------|------|-----------|---------------------|
| 13 | [BarcodeScannerWrapper.kt:29–31](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/main/java/com/example/allergenguard/ui/scanner/BarcodeScannerWrapper.kt#L29-L31) | **Generyczny catch bez logowania** — łapie każdy `Exception` i zwraca `null`, co utrudnia debugowanie (np. gdy GMS Play Services nie jest zainstalowany). | 🟡 Średni | Rozróżnić `UserCancelledException` (zwróć null) od reszty (loguj i rzuć dalej lub zamień na sealed wynik). |
| 14 | [AnalyzeProductUseCase.kt:43](file:///d:/Projekty%20AI/Allergen%20&%20Diet%20Guard/app/src/main/java/com/example/allergenguard/domain/usecase/AnalyzeProductUseCase.kt#L42-L48) | **Logiczny bug — `dietWarnings` wrzucone do `matchedTraces` nie są pokazywane użytkownikowi** — kiedy `dietWarnings.isNotEmpty()`, UseCase zwraca `DANGER`, ale pole `message` jest generyczne („może być niebezpieczny"), a tekst z `dietWarnings` jest wyrzucany. Użytkownik nie wie *dlaczego* produkt jest niebezpieczny (dieta vs alergen). | 🟡 Średni | Dodać `dietWarnings` do `AnalysisResult` i wyświetlić na `ResultScreen`. |

---

## Podsumowanie (max 5 zdań)

Aplikacja ma **solidne fundamenty architektoniczne**: poprawnie stosuje warstwową architekturę MVVM z Hilt, Navigation Compose, StateFlow i `collectAsStateWithLifecycle`. **Najpoważniejszy problem strukturalny** to złamanie kierunku zależności (domain importuje z data — `Resource`), co należy naprawić jako pierwsze. **Drugi krytyczny problem** to testy, które nie kompilują się po dodaniu makroskładników do `Product`. Warstwa danych jest dobrze zrobiona: jawna migracja Room, warunkowe logowanie, jawne timeouty OkHttp, obsługa błędów sieci. Kod jest czytelny, ale wymaga posprzątania martwego kodu (2 pliki/metody) i dodania brakujących testów (dieta, ViewModel).
