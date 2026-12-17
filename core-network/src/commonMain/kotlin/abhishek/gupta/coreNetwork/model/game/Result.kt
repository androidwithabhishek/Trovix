package abhishek.gupta.coreNetwork.model.game

import kotlinx.serialization.Serializable


@Serializable
data class Result(

    val background_image: String,

    val id: Int,

    val name: String,

    val rating: Double? = null,

    val released: String? = null,

    val metacritic: Int? = null,

    )