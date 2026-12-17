package abhishek.gupta.game.domain.model



data class GameDetails(
    val name: String,
    val id: Int,
    val description: String,
    val backgroundImage: String,
    val additionalImage: String?,
    val platforms: List<Platform>,
    val stores: List<Store>,
    val developers: List<Developer>,
    val tags: List<Tag>,

    // --- new fields (all have default values) ---
    val rating: Double = 0.0,
    val ratingsCount: Int = 0,
    val metacritic: Int? = null,
    val released: String? = null,
    val playtime: Int = 0,
    val genres: List<String> = emptyList(),
    val publishers: List<String> = emptyList(),
    val esrbRating: String? = null,
    val website: String = "",
    val ratingBreakdown: List<RatingBreakdown> = emptyList(),
    val alternativeNames: List<String> = emptyList(),
    val isFavorite: Boolean = false
)

data class RatingBreakdown(
    val title: String,
    val percent: Double,
    val count: Int
)

data class Platform(
    val name: String,
    val image: String
)

data class Store(
    val name: String,
    val image: String,
    val gameCount: Int,
    val domain: String
)


data class Developer(
    val name: String,
    val image: String,
    val gameCount: Int
)


data class Tag(
    val name: String,
    val image: String
)