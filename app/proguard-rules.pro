# Reguly R8 dla wydania.
#
# Biblioteki uzyte w projekcie (Retrofit, OkHttp, Room, Hilt, Coil, ML Kit) dostarczaja
# wlasne reguly konsumenckie, wiec nie ma potrzeby ich tu powtarzac. Ponizej sa wylacznie
# przypadki specyficzne dla tej aplikacji, ktorych R8 nie jest w stanie wywnioskowac.

# --- Nazwy stalych enum sa trwalym formatem danych ---
#
# Profil i historia sa zapisywane w Room jako tekst przez `.name`, a odczytywane przez
# `valueOf()` (UserProfileEntity, ScanHistoryEntity, ProductEntity). Gdyby R8 zmienil nazwy
# stalych, kazde kolejne wydanie odczytywaloby zapisany profil jako nieznany i po cichu
# przywracalo ustawienia domyslne - uzytkownik straciby liste swoich alergenow bez zadnego
# komunikatu. Te enumy musza wiec zachowac nazwy miedzy wersjami.
-keep class com.example.allergenguard.domain.model.Allergen { *; }
-keep class com.example.allergenguard.domain.model.Diet { *; }
-keep class com.example.allergenguard.domain.model.SafetyStatus { *; }
-keep class com.example.allergenguard.domain.model.DietCompatibility { *; }

# --- DTO odwzorowywane przez kotlinx.serialization ---
#
# Serializatory sa generowane w czasie kompilacji, ale R8 nie widzi statycznego odwolania
# do metody `serializer()` i potrafi ja usunac. Efektem jest wyjatek dopiero przy pierwszym
# zapytaniu do Open Food Facts, czyli przy kazdym skanowaniu produktu.
-keep,includedescriptorclasses class com.example.allergenguard.data.remote.dto.** { *; }

-keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations, AnnotationDefault

-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

# --- Rejestratory komponentow ML Kit ---
#
# MlKitInitProvider tworzy rejestratory refleksyjnie, po nazwie klasy zapisanej w manifescie.
# R8 nie widzi zadnego odwolania do ich bezargumentowych konstruktorow i je usuwa, przez co
# inicjalizacja ML Kit cicho pada z NoSuchMethodException (poziom W, nie crash) i skaner
# kodow przestaje dzialac. Wykryte na emulatorze przy pierwszym zminifikowanym wydaniu.
-keep class * implements com.google.firebase.components.ComponentRegistrar {
    <init>();
}

# --- Diagnostyka ---
# Zachowanie numerow linii pozwala odczytac stack trace z wydania po zmapowaniu
# przez plik mapping.txt.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
