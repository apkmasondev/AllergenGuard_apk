package com.example.allergenguard.domain.model

import java.text.Normalizer

/**
 * Dopasowuje surowe tagi alergenów z Open Food Facts do alergenów z profilu użytkownika.
 *
 * Porównanie „tag w tag" jest niewystarczające, bo dane społeczności bywają nieregularne.
 * Realne przykłady z produkcyjnego API:
 *
 * - kod `4008400402222` zwraca `traces_tags` jako **jeden** zlepiony ciąg
 *   `"en:en:en:milk  en:nuts  en:soybeans"`,
 * - kod `3168930010265` zwraca `allergens_tags` z wpisem `"fr:avoine"` (owies),
 *   czyli tagiem w innym języku niż kanoniczny `en:`.
 *
 * W obu przypadkach dosłowne porównanie nie znajduje nic i użytkownik uczulony na
 * mleko/orzechy/gluten dostaje wynik „bezpieczny". Fałszywy negatyw jest tu groźniejszy
 * niż fałszywy alarm, więc tagi są najpierw rozbijane i normalizowane, a wszystko,
 * czego nie udało się rozpoznać, jest jawnie raportowane zamiast po cichu pomijane.
 */
object AllergenTagMatcher {

    data class Result(
        val matched: List<Allergen>,
        val unrecognized: List<String>
    )

    /** Separatory: znaki sterujące (w tym U+001F), białe znaki, przecinki, średniki, pionowe kreski. */
    private val SEPARATORS = Regex("[\\p{Cntrl}\\s,;|]+")

    /** Prefiks językowy taksonomii OFF, np. `en:`, `fr:`, `pl:`. Bywa zwielokrotniony. */
    private val LANGUAGE_PREFIX = Regex("^[a-z]{2,3}:")

    fun match(rawTags: List<String>, userAllergens: Collection<Allergen>): Result {
        val relevant = userAllergens.toSet()
        val matched = LinkedHashSet<Allergen>()
        val unrecognized = LinkedHashSet<String>()

        rawTags.asSequence()
            .flatMap { it.split(SEPARATORS) }
            .map(::normalize)
            .filter { it.isNotEmpty() }
            .forEach { token ->
                val allergen = LOOKUP[token]
                when {
                    allergen == null -> unrecognized += token
                    allergen in relevant -> matched += allergen
                }
            }

        return Result(matched.toList(), unrecognized.toList())
    }

    /**
     * Sprowadza pojedynczy token do porównywalnej postaci: usuwa prefiksy językowe,
     * znaki diakrytyczne i ujednolica separatory wyrazów.
     */
    internal fun normalize(rawToken: String): String {
        var token = rawToken.trim().lowercase()
        while (LANGUAGE_PREFIX.containsMatchIn(token)) {
            token = token.replaceFirst(LANGUAGE_PREFIX, "")
        }
        token = Normalizer.normalize(token, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('_', '-')
            .replace('ł', 'l')
            .trim('-', '.', ':')
        return token
    }

    /**
     * Tokeny rozpoznawane jako dany alergen: kanoniczny tag OFF, jego częste dzieci
     * z taksonomii oraz odpowiedniki w językach, które realnie pojawiają się w bazie.
     */
    private val SYNONYMS: Map<Allergen, List<String>> = mapOf(
        Allergen.GLUTEN to listOf(
            "gluten", "gluten-containing-cereals", "cereals-containing-gluten",
            "wheat", "wheat-flour", "durum-wheat", "barley", "rye", "oats", "oat",
            "spelt", "kamut", "triticale",
            "ble", "avoine", "orge", "seigle", "epeautre", "froment",
            "pszenica", "jeczmien", "zyto", "owies", "orkisz", "maka-pszenna"
        ),
        Allergen.PEANUTS to listOf(
            "peanuts", "peanut", "groundnuts", "groundnut", "peanut-oil",
            "arachide", "arachides", "cacahuete", "cacahuetes",
            "orzeszki-ziemne", "orzechy-arachidowe", "fistaszki"
        ),
        Allergen.NUTS to listOf(
            "nuts", "nut", "tree-nuts", "tree-nut",
            "almonds", "almond", "hazelnuts", "hazelnut", "walnuts", "walnut",
            "cashew", "cashews", "cashew-nuts", "pistachio", "pistachios",
            "pecan", "pecans", "pecan-nuts", "macadamia", "macadamia-nuts",
            "brazil-nuts", "brazil-nut", "queensland-nuts",
            "noix", "noisettes", "noisette", "amandes", "amande", "noix-de-cajou",
            "pistaches", "noix-du-bresil", "noix-de-macadamia",
            "orzechy", "migdaly", "orzechy-laskowe", "orzechy-wloskie",
            "nerkowce", "pistacje"
        ),
        Allergen.MILK to listOf(
            "milk", "milks", "lactose", "cream", "butter", "cheese", "whey",
            "casein", "caseinate", "milk-proteins", "milk-protein", "milk-powder",
            "skimmed-milk", "milk-fat", "yogurt", "yoghurt",
            "lait", "lactose-du-lait", "creme", "beurre", "fromage", "petit-lait",
            "proteines-de-lait",
            "mleko", "laktoza", "smietana", "maslo", "ser", "serwatka",
            "bialka-mleka"
        ),
        Allergen.EGGS to listOf(
            "eggs", "egg", "egg-white", "egg-yolk", "egg-powder", "albumin",
            "oeuf", "oeufs", "blanc-d-oeuf", "jaune-d-oeuf",
            "jaja", "jajka", "jajko", "bialko-jaja", "zoltko"
        ),
        Allergen.SOYBEANS to listOf(
            "soybeans", "soybean", "soy", "soya", "soja", "soy-lecithin",
            "soya-lecithin", "lecithine-de-soja", "lecytyna-sojowa"
        ),
        Allergen.FISH to listOf(
            "fish", "fishes", "salmon", "tuna", "cod", "herring", "sardine",
            "sardines", "anchovy", "anchovies", "mackerel", "trout",
            "poisson", "poissons", "saumon", "thon", "anchois",
            "ryby", "ryba", "losos", "tunczyk", "dorsz", "sledz", "sardele"
        ),
        Allergen.CRUSTACEANS to listOf(
            "crustaceans", "crustacean", "shrimp", "shrimps", "prawn", "prawns",
            "crab", "crabs", "lobster", "crayfish",
            "crustaces", "crevette", "crevettes", "crabe", "homard",
            "skorupiaki", "krewetki", "krab", "homar", "raki"
        ),
        Allergen.CELERY to listOf(
            "celery", "celeriac", "celery-root", "celery-leaves",
            "celeri", "celeri-rave",
            "seler", "seler-naciowy", "korzen-selera"
        ),
        Allergen.MUSTARD to listOf(
            "mustard", "mustard-seeds", "mustard-flour",
            "moutarde", "graines-de-moutarde",
            "gorczyca", "musztarda", "nasiona-gorczycy"
        ),
        Allergen.SESAME_SEEDS to listOf(
            "sesame-seeds", "sesame", "sesame-seed", "sesamum", "sesame-oil",
            "sesame-paste", "tahini",
            "graines-de-sesame",
            "sezam", "nasiona-sezamu", "susan"
        ),
        Allergen.SULPHUR_DIOXIDE_AND_SULPHITES to listOf(
            "sulphur-dioxide-and-sulphites", "sulphur-dioxide", "sulfur-dioxide",
            "sulphites", "sulfites", "sulfite", "sulphite",
            "anhydride-sulfureux", "dioxyde-de-soufre",
            "dwutlenek-siarki", "siarczyny",
            "e220", "e221", "e222", "e223", "e224", "e225", "e226", "e227", "e228"
        ),
        Allergen.LUPIN to listOf(
            "lupin", "lupine", "lupins", "lupin-flour",
            "lupine-flour", "farine-de-lupin",
            "lubin", "maka-lubinowa"
        ),
        Allergen.MOLLUSCS to listOf(
            "molluscs", "mollusc", "mollusks", "mollusk", "squid", "octopus",
            "mussels", "mussel", "oysters", "oyster", "snails", "scallops", "clams",
            "mollusques", "calamar", "poulpe", "moules", "huitres", "escargots",
            "mieczaki", "malze", "osmiornica", "kalmar", "ostrygi", "slimaki"
        )
    )

    private val LOOKUP: Map<String, Allergen> = buildMap {
        SYNONYMS.forEach { (allergen, tokens) ->
            put(normalize(allergen.tag), allergen)
            tokens.forEach { put(normalize(it), allergen) }
        }
    }
}
