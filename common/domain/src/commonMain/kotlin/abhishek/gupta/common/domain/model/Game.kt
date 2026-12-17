package abhishek.gupta.common.domain.model

data class Game(
    val id: Int,
    val name: String,
    val imageUrl: String,
    val rating: Double? = null,
    val released: String? = null,
    val metacritic: Int? = null
)