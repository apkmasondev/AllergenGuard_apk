# Plan projektu: Allergen & Diet Guard (Android)

## Cel
Aplikacja na Androida skanująca kod EAN produktu (kamera), pobierająca dane o produkcie
z Open Food Facts i pokazująca użytkownikowi czytelny werdykt (ZIELONY / CZERWONY) na
podstawie jego profilu dietetyczno-alergicznego.

## Stack technologiczny
- **Język / UI**: Kotlin + Jetpack Compose
- **Skanowanie kodów**: ML Kit Barcode Scanning (Google Play Services) — offline, szybkie,
  bez ręcznego zarządzania kamerą przy użyciu wariantu Code Scanner API
- **Sieć**: Retrofit + OkHttp + kotlinx.serialization (lub Moshi)
- **Baza lokalna**: Room (cache produktów, profil użytkownika, historia skanów)
- **Async**: Kotlin Coroutines + Flow
- **DI**: Hilt
- **Architektura**: MVVM + Repository pattern
- **Min SDK**: 26 (Android 8.0) — bezpieczny kompromis pokrycia i nowoczesnego API

## Źródło danych
- **Open Food Facts REST API** (darmowe, bez klucza API, community-driven)
  - Endpoint produktu: `https://world.openfoodfacts.org/api/v2/product/{barcode}.json`
  - Zwraca m.in.: nazwę, markę, skład (`ingredients_text`), alergeny (`allergens_tags`),
    tagi diet (`labels_tags`, np. `en:vegan`, `en:gluten-free`), zdjęcie produktu
  - Uwaga: pokrycie bazy jest nierówne — nie każdy produkt (szczególnie lokalny, polski)
    będzie w bazie. Trzeba zaprojektować UX na wypadek braku wyniku (np. opcja ręcznego
    zgłoszenia / dodania produktu do OFF).

## Struktura modułów
```
app/
├── data/
│   ├── remote/        # Retrofit API service, DTO
│   ├── local/          # Room: entities, DAO, database
│   └── repository/     # ProductRepository (łączy remote + local + cache)
├── domain/
│   ├── model/          # Product, UserProfile, DietRule, ScanResult
│   └── usecase/        # EvaluateProductUseCase (logika ZIELONY/CZERWONY)
├── ui/
│   ├── scanner/         # ekran skanowania (CameraX + ML Kit overlay)
│   ├── result/          # ekran wyniku (werdykt + szczegóły składu)
│   ├── profile/         # ustawienia alergii/diet użytkownika
│   └── history/         # historia zeskanowanych produktów
└── di/                  # moduły Hilt
```

## Kluczowa logika: silnik reguł (EvaluateProductUseCase)
1. Wejście: `Product` (dane z OFF) + `UserProfile` (lista alergenów do unikania,
   wybrana dieta: wegańska / bezglutenowa / keto / itd.)
2. Sprawdzenie `allergens_tags` produktu przeciw liście alergenów użytkownika
   → jeśli trafienie → **CZERWONY** z konkretnym powodem ("zawiera: orzeszki ziemne")
3. Sprawdzenie zgodności z wybraną dietą przez `labels_tags` (jeśli brak tagu diety,
   traktować jako "nieznane", nie jako "bezpieczne" — pokazać żółty/neutralny status,
   nie fałszywe zielone)
4. Fallback: jeśli brak danych o składzie w ogóle → komunikat "Brak danych, sprawdź
   etykietę ręcznie" (nigdy nie zgadywać/nie fabrykować bezpieczeństwa produktu)

## Etapy realizacji (dla agenta — kolejność zadań)

### Etap 1 — szkielet projektu
- Inicjalizacja projektu Android Studio (Kotlin, Compose, min SDK 26)
- Konfiguracja Hilt, Retrofit, Room, ML Kit w `build.gradle`
- Podstawowa nawigacja (Navigation Compose) między ekranami: Scanner, Result, Profile, History

### Etap 2 — skanowanie
- Integracja ML Kit Barcode Scanning (obsługa formatów EAN-13/EAN-8/UPC-A)
- Ekran skanera z podglądem kamery i overlayem
- Obsługa uprawnień do kamery (jeśli nie używamy wariantu Code Scanner bez uprawnień)

### Etap 3 — integracja z Open Food Facts
- `ProductApiService` (Retrofit) + DTO odpowiadające strukturze JSON z OFF
- `ProductRepository`: strategia cache-first (Room) → fallback do sieci
- Obsługa błędów: brak internetu, produkt nienaleziony, timeout

### Etap 4 — profil użytkownika
- Ekran ustawień: wybór alergenów (multi-select z predefiniowanej listy: gluten, orzechy,
  laktoza, jaja, soja, skorupiaki itd.) + wybór diety (single-select)
- Zapis profilu w Room (lokalnie, bez konta/logowania na start)

### Etap 5 — silnik oceny i ekran wyniku
- Implementacja `EvaluateProductUseCase` wg logiki opisanej wyżej
- Ekran wyniku: duży, czytelny status (kolor + ikona), rozwijany szczegół składu,
  zdjęcie produktu

### Etap 6 — historia i cache
- Lista ostatnio skanowanych produktów (Room)
- Możliwość ponownego wyświetlenia wyniku bez ponownego skanowania

### Etap 7 — polish
- Obsługa trybu offline (pokaż dane z cache, oznacz jako "może być nieaktualne")
- Podstawowe testy jednostkowe dla `EvaluateProductUseCase` (logika reguł to serce appki)
- Ikona, splash screen, podstawowy branding

## Rzeczy, których agent NIE powinien robić
- **Nie scrapować** Google/Ceneo/Allegro — narusza ToS tych serwisów, ryzyko prawne
  przy jakiejkolwiek publikacji lub komercyjnym użyciu
- **Nie wnioskować kraju pochodzenia/właściciela firmy z prefiksu EAN** — prefiks GS1
  oznacza tylko kraj rejestracji kodu, nie miejsce produkcji ani podatków
- **Nie zgadywać** statusu bezpieczeństwa produktu przy braku danych — zawsze jawnie
  komunikować "brak danych", nigdy nie domyślnie "bezpieczne"
- **Nie zakładać** integracji z Amazon Product Advertising API ani Google Shopping —
  te API praktycznie niedostępne dla małego/hobby projektu

## Możliwe rozszerzenia (poza MVP)
- Zgłaszanie/edycja danych produktu bezpośrednio do Open Food Facts (crowdsourcing)
- Wsparcie wielu profili w rodzinie (np. dziecko z alergią + rodzic na diecie)
- Powiadomienia push przy zmianie składu obserwowanego produktu (wymaga własnego backendu)
- Rozszerzenie o polskie produkty przez zachęcanie do współtworzenia bazy OFF
