package com.example.allergenguard.domain.model

enum class Allergen(val tag: String, val displayName: String) {
    GLUTEN("en:gluten", "Gluten"),
    PEANUTS("en:peanuts", "Orzeszki ziemne"),
    NUTS("en:nuts", "Orzechy"),
    MILK("en:milk", "Mleko"),
    EGGS("en:eggs", "Jaja"),
    SOYBEANS("en:soybeans", "Soja"),
    FISH("en:fish", "Ryby"),
    CRUSTACEANS("en:crustaceans", "Skorupiaki"),
    CELERY("en:celery", "Seler"),
    MUSTARD("en:mustard", "Gorczyca"),
    SESAME_SEEDS("en:sesame-seeds", "Nasiona sezamu"),
    SULPHUR_DIOXIDE_AND_SULPHITES("en:sulphur-dioxide-and-sulphites", "Dwutlenek siarki i siarczyny"),
    LUPIN("en:lupin", "Łubin"),
    MOLLUSCS("en:molluscs", "Mięczaki")
}
