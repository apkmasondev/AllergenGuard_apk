# Changelog

All notable changes to this project will be documented in this file.

## [Unreleased]

### Added

- Możliwość ustawienia zapotrzebowania kalorycznego (1000–4000 kcal) w profilu i onboardingu.
- Onboarding konfigurujący alergeny i dietę przed pierwszym skanem.
- Lokalna historia skanów z wyszukiwaniem po nazwie lub kodzie, filtrowaniem i usuwaniem.
- Oznaczanie produktów jako ulubione z poziomu wyniku analizy i historii.
- Ręczne wpisywanie kodu kreskowego jako alternatywa dla skanera.
- Dolna nawigacja: Skanuj, Historia i Profil.
- Jasny i ciemny motyw, semantyczny design system oraz responsywne układy.
- Metadane źródła i czasu aktualizacji produktu na ekranie wyniku.
- Ocena kompletności danych produktu uwzględniająca dane wymagane przez aktywną dietę.
- Jawne migracje Room: `MIGRATION_4_5` dla onboardingu i historii, `MIGRATION_5_6`
  dla celu kalorycznego, `MIGRATION_6_7` dla ulubionych produktów oraz `MIGRATION_7_8`
  dodająca indeksy `scannedAt` i `barcode` na tabeli historii.
- Podpisywanie wydania oparte na `keystore.properties` spoza repozytorium oraz
  minifikacja R8 wraz z regułami chroniącymi nazwy stałych enum, rejestratory ML Kit
  i serializatory DTO.

### Changed

- Ujednolicono wygląd ekranu startowego, profilu, historii i wyniku analizy.
- Makroskładniki na 100 g są prezentowane jako animowane okręgi, a energia jako osobny
  pasek pokazujący udział w dziennym celu kalorycznym.
- Ekran wyniku podzielono na status, uzasadnienie, dane produktu, wartości odżywcze,
  źródło i ostrzeżenie.
- Ekran skanera pokazuje aktywny profil, wyróżnia wybraną dietę i udostępnia ostatnie skany.
- Uporządkowano układy dla wąskich ekranów oraz długich nazw, etykiet i dat.
- Wspólne karty, nagłówki, kształty i odstępy przeniesiono do reużywalnych komponentów
  oraz semantycznych tokenów UI.
- Teksty interfejsu przeniesiono do `strings.xml`.

### Security

- Dopasowanie alergenów rozpoznaje tagi Open Food Facts podane w innym języku
  (`fr:avoine`), zlepione w jeden ciąg znakami sterującymi oraz pochodne z taksonomii
  (`en:wheat`, `en:hazelnut`, `en:cream`). Wcześniejsze dosłowne porównanie ciągów
  przepuszczało realne produkty jako bezpieczne.
- Nierozpoznany tag alergenu sprowadza wynik do `UNKNOWN` i jest wypisywany
  użytkownikowi, zamiast być milcząco pominięty.
- Pusta lista alergenów z Open Food Facts nie jest już traktowana jako potwierdzony brak
  alergenów, chyba że produkt ma wpisany skład.

### Fixed

- Przywrócono poprawne uruchamianie skanera kodów na emulatorze i fizycznych urządzeniach.
- Usunięto błąd powodujący zamknięcie aplikacji podczas uruchamiania po aktualizacji zależności.
- Otwarcie wpisu historii nie tworzy duplikatu skanu.
- Długie etykiety w historii nie rozpychają kolumny z datą i godziną.
- Błędy historii, profilu i pobierania produktu są widoczne w UI.
- Ponawianie pobierania produktu restartuje przepływ repozytorium.
- Poprawiono odstępy wynikające z obsługi pasków systemowych i dolnej nawigacji.

### Earlier milestones

- Utworzono projekt Android w Kotlinie i Jetpack Compose z nawigacją typu Single Activity.
- Wdrożono architekturę MVVM z warstwami danych, domeny i UI oraz wstrzykiwaniem Hilt.
- Skonfigurowano Retrofit, OkHttp i Kotlinx Serialization do komunikacji z Open Food Facts.
- Dodano Room jako lokalne źródło prawdy dla produktów, profilu i historii skanów.
- Zaimplementowano analizę alergenów, możliwych śladów i zgodności z dietą wraz z testami
  logiki biznesowej.
- Dodano pobieranie i lokalne przechowywanie białka, węglowodanów, tłuszczu oraz energii.
