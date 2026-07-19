package com.example.allergenguard.domain.model

enum class Diet(val tag: String?, val displayName: String) {
    NONE(null, "Brak specjalnej diety"),
    VEGAN("en:vegan", "Wegańska"),
    VEGETARIAN("en:vegetarian", "Wegetariańska"),
    GLUTEN_FREE("en:gluten-free", "Bezglutenowa")
}
