# Changelog

All notable changes to this project will be documented in this file.

## [Unreleased]
### Added
- Możliwość ustawienia zapotrzebowania kalorycznego (1000 - 4000 kcal) w ekranie Profilu.
- Krok kaloryczności w Onboardingu.
- Onboarding konfigurujący alergeny i dietę przed pierwszym skanem.
- Lokalna historia skanów z filtrowaniem, usuwaniem i podglądem ostatnich produktów.
- Ręczne wpisywanie kodu kreskowego jako alternatywa dla skanera.
- Dolna nawigacja: Skanuj, Historia i Profil.
- Jasny motyw, semantyczny design system i responsywne układy dla szerokich okien.
- Metadane źródła i czasu aktualizacji produktu na ekranie wyniku.
- Migracja bazy danych Room: `MIGRATION_4_5` oraz `MIGRATION_5_6` obsługująca pole `dailyCalories`.

### Changed
- Całkowite przepisanie widoku Makroskładników na nową koncepcję z efektem okręgów używając rysowania za pomocą `Canvas`. Procenty udziału względem zapotrzebowania wyliczane są na żywo.
- Układ wizualny dostosowuje się w pełni responsywnie dzięki `FlowRow`.
- Ekran wyniku podzielono na status, uzasadnienie, dane produktu, źródło i ostrzeżenie.
- Ekran skanera pokazuje aktywny profil i ostatnie skany.
- Wspólne elementy UI przeniesiono do `ui/components`.
- Teksty interfejsu przeniesiono do `strings.xml`.

### Fixed
- Otwarcie wpisu historii nie tworzy duplikatu skanu.
- Błędy historii, profilu i pobierania produktu są widoczne w UI.
- Ponawianie pobierania produktu restartuje przepływ repozytorium.

### Previous work
- Wdrożenie zaleceń z Audytu Kodu i Architektury:
  - Przeniesienie `Resource.kt` do odpowiedniego pakietu domenowego `domain/common`.
  - Usunięcie zduplikowanych bibliotek z build.gradle i wyciągnięcie URL API do wstrzykiwanego przez Gradle `BuildConfig`.
  - Dopracowanie testów jednostkowych dla UI oraz logiki biznesowej pod kątem bezpieczeństwa diety.
  - Implementacja bazy danych, migracji (do v3) i Room bez błędów związanych z kompilatorem KSP.
  - Dodano `dietWarnings` w UseCase do informowania uzytkownika o potencjalnym braku weganizmu/wegetarianizmu produktu, opierajac na tagach API.
- Wdrożenie Etapu 6: Ulepszenie Profilu i Makroskładniki.
- Wyciągnięcie i parsuje dane o makroskładnikach (białko, węglowodany, tłuszcze, kcal) z Open Food Facts API (`NutrimentsDto`).
- Wyświetlanie tabeli wartości odżywczych na `ResultScreen` w formie okrągłych komponentów w karcie.
- Rozbudowa bazy danych `Room` o makroskładniki (jawna `Migration(1, 2)`).
### Changed
- Całkowity redesign `ProfileScreen` na nowy styl glassmorphism Premium z pulsującym w tle tłem i lepszą typografią.
- Wdrożenie Etapu 5: Analiza i Ekran Wyników.
- Implementacja logiki biznesowej `AnalyzeProductUseCase` określającej status `SAFE`, `WARNING` i `DANGER` na podstawie zderzenia alergenów profilu z alergenami i śladami (`traces`) produktu.
- Utworzenie testów jednostkowych (`AnalyzeProductUseCaseTest`) sprawdzających algorytm analizy bezpieczeństwa.
- Stworzenie pełnego ekranu `ResultScreen` wyświetlającego zdjęcie, skład i werdykt. Premium UI ze wsparciem pulsacji (np. czerwony alert `DANGER`).
- Wdrożenie Etapu 4: Profil Użytkownika.
- Stworzenie encji, bazy Room i repozytorium dla `UserProfile` ze strategią stałego klucza.
- Premium UI (`ProfileScreen`) z efektem "Pill" dla multi-select alergenów i single-select diety, animacjami zaznaczania i glassmorphismem.
- Zmiana `Navigation.kt` wprowadzająca minimalistyczną nawigację w postaci okrągłej ikony profilu (person) na głównym ekranie skanera (prawy górny róg).
- Implementacja bazy danych Room (`AppDatabase`, `ProductDao`, `ProductEntity`) działającej jako Single Source of Truth dla danych produktów.
- Skonfigurowanie Retrofit i okhttp wraz z `kotlinx.serialization` (DTO) do komunikacji z bazą OFF.
- Wdrożenie `ProductRepositoryImpl` łączącego zapytania sieciowe z lokalnym cache (zwracającego `Flow<Resource<Product>>`).
- Dodanie klas `BarcodeScannerWrapper` oraz `ScannerViewModel` obsługujących logikę skanowania.
- Zbudowanie premium UI dla ekranu skanera (`ScannerScreen`) zawierającego customowe animacje, tętniący przycisk akcji (glassmorphism/glowing) oraz mroczny, nowoczesny gradient.
- Zaktualizowanie nawigacji o `ScannerScreen`.
- Inicjalizacja projektu za pomocą Android CLI (Kotlin, Compose, AGP 9.0).
- Konfiguracja zależności: Hilt, Retrofit, Room, ML Kit Barcode Scanning, Navigation Compose.
- Utworzenie bazowej struktury pakietów pod architekturę MVVM + Clean Architecture (warstwy data, domain, ui, di).
- Dodanie bazowej klasy `AllergenGuardApp`.
