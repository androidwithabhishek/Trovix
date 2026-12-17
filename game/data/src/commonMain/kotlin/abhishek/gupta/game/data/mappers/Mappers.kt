package abhishek.gupta.game.data.mappers

import abhishek.gupta.game.domain.model.Developer
import abhishek.gupta.game.domain.model.GameDetails
import abhishek.gupta.game.domain.model.Platform
import abhishek.gupta.game.domain.model.RatingBreakdown
import abhishek.gupta.game.domain.model.Store
import abhishek.gupta.game.domain.model.Tag
import abhishek.gupta.coreNetwork.model.gameDetails.GameDetailsResponse


fun GameDetailsResponse.toDomainGameDetails():GameDetails {

    return GameDetails(
        name = name,
        id = id,
        description = description_raw,
        backgroundImage = background_image,
        additionalImage = background_image_additional,
        platforms = platforms.map {
            Platform(
                name = it.platform.name,
                image = it.platform.image_background
            )
        },
        stores = stores.map {
            Store(
                name = it.store.name,
                image = it.store.image_background,
                gameCount = it.store.games_count,
                domain = it.store.domain
            )
        },
        developers = developers.map {
            Developer(
                name = it.name,
                image = it.image_background,
                gameCount = it.games_count
            )
        },
        tags = tags.map {
            Tag(
                name = it.name,
                image = it.image_background
            )
        },
        rating = rating,
        ratingsCount = ratings_count,
        metacritic = metacritic,
        released = released,
        playtime = playtime,
        genres = genres.map { it.name },
        publishers = publishers.map { it.name },
        esrbRating = esrb_rating?.name?.takeIf { it.isNotBlank() },
        website = website,
        ratingBreakdown = ratings.map {
            RatingBreakdown(
                title = it.title,
                percent = it.percent,
                count = it.count
            )
        },
        alternativeNames = alternative_names
    )


}