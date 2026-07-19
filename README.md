# Allergen & Diet Guard

Aplikacja Android porównująca dane produktu z Open Food Facts z lokalnym profilem
alergenów i diety użytkownika. Dane profilu oraz historia skanów pozostają na urządzeniu.

## Główne funkcje

- onboarding konfigurujący alergeny i dietę,
- skanowanie EAN/UPC przez Google Code Scanner bez uprawnienia `CAMERA`,
- ręczne wpisanie kodu kreskowego,
- analiza alergenów, śladów oraz diet: wegańskiej, wegetariańskiej i bezglutenowej,
- ocena kompletności danych dopasowana do aktywnego profilu i wybranej diety,
- jawny stan niepełnych danych zamiast zgadywania bezpieczeństwa produktu,
- wartości odżywcze na 100 g oraz udział energii w ustawionym celu kalorycznym,
- lokalny cache produktów i czytelny tryb offline,
- lokalna historia skanów z wyszukiwaniem, filtrowaniem, ulubionymi i usuwaniem,
- jasny i ciemny motyw oraz układy dostosowane do szerszych ekranów.

## Architektura

Kod jest podzielony według funkcji i warstw:

```text
ui/<feature>        ekrany Compose i ViewModele
ui/components       współdzielone komponenty UI
domain/model        modele niezależne od Androida
domain/usecase      logika analizy produktu
domain/repository   kontrakty źródeł danych
data/local          Room: encje i DAO
data/remote         Retrofit DTO/API
data/repository     implementacje repozytoriów
di                  moduły Hilt
theme               kolory, typografia i semantyczne kolory statusów
```

Przepływ danych jest jednokierunkowy: UI wysyła zdarzenia do ViewModelu, a ViewModel
udostępnia niemutowalny `StateFlow`. UI nie korzysta bezpośrednio z DAO ani API.

## Dane i prywatność

- Room jest źródłem prawdy dla profilu, produktów i historii.
- Baza ma wersję 7; migracje są jawne, a schematy są eksportowane do `app/schemas`.
- Profil i historia są wykluczone z backupu oraz transferu między urządzeniami.
- Wynik nie zastępuje etykiety produktu; brak informacji w Open Food Facts jest
  prezentowany jako `UNKNOWN`.

## Uruchamianie kontroli jakości

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat compileDebugAndroidTestKotlin
.\gradlew.bat lintDebug
.\gradlew.bat assembleDebug
```

Test instrumentalny wymaga emulatora lub urządzenia. Debug APK jest generowany w
`app/build/outputs/apk/debug/app-debug.apk`.
