package com.example.superlighting.data.local

import com.example.superlighting.R
import com.example.superlighting.domain.model.BorderStyleItem

/**
 * Dữ liệu border style theo category, map đến SVG drawable thật.
 * Categories: Animal, Emoji, Flower, Love
 */
object BorderStyleData {

    private val categories: Map<String, List<BorderStyleItem>> by lazy {
        mapOf(
            "animal" to animalItems(),
            "emoji" to emojiItems(),
            "flower" to flowerItems(),
            "love" to loveItems(),
            "game" to gameItems(),
            "trend" to trendItems()
        )
    }

    fun getCategories(): List<String> = listOf("Animal", "Emoji", "Flower", "Love", "Game", "Trend")

    fun getItemsByCategory(category: String): List<BorderStyleItem> {
        return categories[category.lowercase()] ?: emptyList()
    }

    private fun animalItems(): List<BorderStyleItem> = listOf(
        BorderStyleItem(id = 100, iconResId = R.drawable.animal2, name = "Animal 1"),
        BorderStyleItem(id = 101, iconResId = R.drawable.animal3, name = "Animal 2"),
        BorderStyleItem(id = 102, iconResId = R.drawable.animal4, name = "Animal 3"),
        BorderStyleItem(id = 103, iconResId = R.drawable.animal5, name = "Animal 4"),
        BorderStyleItem(id = 104, iconResId = R.drawable.animal6, name = "Animal 5"),
        BorderStyleItem(id = 105, iconResId = R.drawable.animal7, name = "Animal 6"),
        BorderStyleItem(id = 106, iconResId = R.drawable.animal8, name = "Animal 7"),
        BorderStyleItem(id = 107, iconResId = R.drawable.animal9, name = "Animal 8"),
        BorderStyleItem(id = 108, iconResId = R.drawable.animal10, name = "Animal 9"),
        BorderStyleItem(id = 109, iconResId = R.drawable.animal11, name = "Animal 10"),
        BorderStyleItem(id = 110, iconResId = R.drawable.animal12, name = "Animal 11"),
        BorderStyleItem(id = 111, iconResId = R.drawable.animal13, name = "Animal 12"),
        BorderStyleItem(id = 112, iconResId = R.drawable.animal14, name = "Animal 13"),
        BorderStyleItem(id = 113, iconResId = R.drawable.animal15, name = "Animal 14"),
        BorderStyleItem(id = 114, iconResId = R.drawable.animal16, name = "Animal 15"),
        BorderStyleItem(id = 115, iconResId = R.drawable.animal17, name = "Animal 16"),
        BorderStyleItem(id = 116, iconResId = R.drawable.animal18, name = "Animal 17"),
        BorderStyleItem(id = 117, iconResId = R.drawable.animal19, name = "Animal 18"),
        BorderStyleItem(id = 118, iconResId = R.drawable.animal20, name = "Animal 19"),
        BorderStyleItem(id = 119, iconResId = R.drawable.animal21, name = "Animal 20"),
        BorderStyleItem(id = 120, iconResId = R.drawable.animal22, name = "Animal 21"),
        BorderStyleItem(id = 121, iconResId = R.drawable.animal23, name = "Animal 22"),
        BorderStyleItem(id = 122, iconResId = R.drawable.animal24, name = "Animal 23"),
        BorderStyleItem(id = 123, iconResId = R.drawable.animal25, name = "Animal 24"),
        BorderStyleItem(id = 124, iconResId = R.drawable.animal26, name = "Animal 25"),
        BorderStyleItem(id = 125, iconResId = R.drawable.animal27, name = "Animal 26"),
        BorderStyleItem(id = 126, iconResId = R.drawable.animal28, name = "Animal 27"),
        BorderStyleItem(id = 127, iconResId = R.drawable.animal29, name = "Animal 28"),
        BorderStyleItem(id = 128, iconResId = R.drawable.animal30, name = "Animal 29")
    )

    private fun emojiItems(): List<BorderStyleItem> = listOf(
        BorderStyleItem(id = 200, iconResId = R.drawable.emoji1, name = "Emoji 1"),
        BorderStyleItem(id = 201, iconResId = R.drawable.emoji2, name = "Emoji 2"),
        BorderStyleItem(id = 202, iconResId = R.drawable.emoji3, name = "Emoji 3"),
        BorderStyleItem(id = 203, iconResId = R.drawable.emoji4, name = "Emoji 4"),
        BorderStyleItem(id = 204, iconResId = R.drawable.emoji5, name = "Emoji 5"),
        BorderStyleItem(id = 205, iconResId = R.drawable.emoji6, name = "Emoji 6"),
        BorderStyleItem(id = 206, iconResId = R.drawable.emoji7, name = "Emoji 7"),
        BorderStyleItem(id = 207, iconResId = R.drawable.emoji8, name = "Emoji 8"),
        BorderStyleItem(id = 208, iconResId = R.drawable.emoji9, name = "Emoji 9"),
        BorderStyleItem(id = 209, iconResId = R.drawable.emoji10, name = "Emoji 10"),
        BorderStyleItem(id = 210, iconResId = R.drawable.emoji11, name = "Emoji 11"),
        BorderStyleItem(id = 211, iconResId = R.drawable.emoji12, name = "Emoji 12"),
        BorderStyleItem(id = 212, iconResId = R.drawable.emoji13, name = "Emoji 13"),
        BorderStyleItem(id = 213, iconResId = R.drawable.emoji14, name = "Emoji 14"),
        BorderStyleItem(id = 214, iconResId = R.drawable.emoji15, name = "Emoji 15"),
        BorderStyleItem(id = 215, iconResId = R.drawable.emoji16, name = "Emoji 16"),
        BorderStyleItem(id = 216, iconResId = R.drawable.emoji17, name = "Emoji 17"),
        BorderStyleItem(id = 217, iconResId = R.drawable.emoji18, name = "Emoji 18"),
        BorderStyleItem(id = 218, iconResId = R.drawable.emoji19, name = "Emoji 19"),
        BorderStyleItem(id = 219, iconResId = R.drawable.emoji20, name = "Emoji 20"),
        BorderStyleItem(id = 220, iconResId = R.drawable.emoji21, name = "Emoji 21"),
        BorderStyleItem(id = 221, iconResId = R.drawable.emoji22, name = "Emoji 22"),
        BorderStyleItem(id = 222, iconResId = R.drawable.emoji23, name = "Emoji 23"),
        BorderStyleItem(id = 223, iconResId = R.drawable.emoji24, name = "Emoji 24"),
        BorderStyleItem(id = 224, iconResId = R.drawable.emoji25, name = "Emoji 25"),
        BorderStyleItem(id = 225, iconResId = R.drawable.emoji26, name = "Emoji 26"),
        BorderStyleItem(id = 226, iconResId = R.drawable.emoji29, name = "Emoji 27")
    )

    private fun flowerItems(): List<BorderStyleItem> = listOf(
        BorderStyleItem(id = 300, iconResId = R.drawable.flower1, name = "Flower 1"),
        BorderStyleItem(id = 301, iconResId = R.drawable.flower10, name = "Flower 2"),
        BorderStyleItem(id = 302, iconResId = R.drawable.flower11, name = "Flower 3"),
        BorderStyleItem(id = 303, iconResId = R.drawable.flower12, name = "Flower 4"),
        BorderStyleItem(id = 304, iconResId = R.drawable.flower13, name = "Flower 5"),
        BorderStyleItem(id = 305, iconResId = R.drawable.flower14, name = "Flower 6"),
        BorderStyleItem(id = 306, iconResId = R.drawable.flower15, name = "Flower 7"),
        BorderStyleItem(id = 307, iconResId = R.drawable.flower16, name = "Flower 8"),
        BorderStyleItem(id = 308, iconResId = R.drawable.flower17, name = "Flower 9"),
        BorderStyleItem(id = 309, iconResId = R.drawable.flower18, name = "Flower 10"),
        BorderStyleItem(id = 310, iconResId = R.drawable.flower19, name = "Flower 11")
    )

    private fun loveItems(): List<BorderStyleItem> = listOf(
        BorderStyleItem(id = 400, iconResId = R.drawable.love1, name = "Love 1"),
        BorderStyleItem(id = 401, iconResId = R.drawable.love2, name = "Love 2"),
        BorderStyleItem(id = 402, iconResId = R.drawable.love3, name = "Love 3"),
        BorderStyleItem(id = 403, iconResId = R.drawable.love4, name = "Love 4"),
        BorderStyleItem(id = 404, iconResId = R.drawable.love5, name = "Love 5"),
        BorderStyleItem(id = 405, iconResId = R.drawable.love6, name = "Love 6"),
        BorderStyleItem(id = 406, iconResId = R.drawable.love7, name = "Love 7"),
        BorderStyleItem(id = 407, iconResId = R.drawable.love8, name = "Love 8"),
        BorderStyleItem(id = 408, iconResId = R.drawable.love9, name = "Love 9"),
        BorderStyleItem(id = 409, iconResId = R.drawable.love10, name = "Love 9"),
        BorderStyleItem(id = 410, iconResId = R.drawable.love11, name = "Love 10"),
        BorderStyleItem(id = 411, iconResId = R.drawable.love12, name = "Love 11"),
        BorderStyleItem(id = 412, iconResId = R.drawable.love13, name = "Love 12"),
        BorderStyleItem(id = 413, iconResId = R.drawable.love14, name = "Love 13"),
        BorderStyleItem(id = 414, iconResId = R.drawable.love15, name = "Love 14"),
        BorderStyleItem(id = 415, iconResId = R.drawable.love16, name = "Love 15"),
        BorderStyleItem(id = 416, iconResId = R.drawable.love17, name = "Love 16"),
        BorderStyleItem(id = 417, iconResId = R.drawable.love18, name = "Love 17"),
        BorderStyleItem(id = 418, iconResId = R.drawable.love19, name = "Love 18"),
        BorderStyleItem(id = 419, iconResId = R.drawable.love20, name = "Love 19"),
        BorderStyleItem(id = 420, iconResId = R.drawable.love21, name = "Love 20"),
        BorderStyleItem(id = 421, iconResId = R.drawable.love22, name = "Love 21"),
        BorderStyleItem(id = 422, iconResId = R.drawable.love23, name = "Love 22"),
        BorderStyleItem(id = 423, iconResId = R.drawable.love24, name = "Love 23"),
        BorderStyleItem(id = 424, iconResId = R.drawable.love25, name = "Love 24"),
        BorderStyleItem(id = 425, iconResId = R.drawable.love26, name = "Love 25"),
        BorderStyleItem(id = 426, iconResId = R.drawable.love27, name = "Love 26"),
        BorderStyleItem(id = 427, iconResId = R.drawable.love28, name = "Love 27")
    )

    private fun gameItems(): List<BorderStyleItem> = listOf(
        BorderStyleItem(id = 500, iconResId = R.drawable.game1, name = "Game 1"),
        BorderStyleItem(id = 501, iconResId = R.drawable.game2, name = "Game 2"),
        BorderStyleItem(id = 502, iconResId = R.drawable.game3, name = "Game 3"),
        BorderStyleItem(id = 503, iconResId = R.drawable.game4, name = "Game 4"),
        BorderStyleItem(id = 504, iconResId = R.drawable.game5, name = "Game 5"),
        BorderStyleItem(id = 505, iconResId = R.drawable.game6, name = "Game 6"),
        BorderStyleItem(id = 506, iconResId = R.drawable.game7, name = "Game 7"),
        BorderStyleItem(id = 507, iconResId = R.drawable.game8, name = "Game 8"),
        BorderStyleItem(id = 508, iconResId = R.drawable.game9, name = "Game 9"),
        BorderStyleItem(id = 509, iconResId = R.drawable.game10, name = "Game 10"),
        BorderStyleItem(id = 510, iconResId = R.drawable.game11, name = "Game 11"),
        BorderStyleItem(id = 511, iconResId = R.drawable.game12, name = "Game 12"),
        BorderStyleItem(id = 512, iconResId = R.drawable.game13, name = "Game 13"),
        BorderStyleItem(id = 513, iconResId = R.drawable.game14, name = "Game 14"),
        BorderStyleItem(id = 514, iconResId = R.drawable.game15, name = "Game 15"),
        BorderStyleItem(id = 515, iconResId = R.drawable.game16, name = "Game 16"),
        BorderStyleItem(id = 516, iconResId = R.drawable.game17, name = "Game 17"),
        BorderStyleItem(id = 517, iconResId = R.drawable.game18, name = "Game 18"),
        BorderStyleItem(id = 518, iconResId = R.drawable.game19, name = "Game 19"),
        BorderStyleItem(id = 519, iconResId = R.drawable.game20, name = "Game 20"),
        BorderStyleItem(id = 520, iconResId = R.drawable.game21, name = "Game 21"),
        BorderStyleItem(id = 521, iconResId = R.drawable.game22, name = "Game 22"),
        BorderStyleItem(id = 522, iconResId = R.drawable.game23, name = "Game 23"),
        BorderStyleItem(id = 523, iconResId = R.drawable.game24, name = "Game 24"),
        BorderStyleItem(id = 524, iconResId = R.drawable.game25, name = "Game 25"),
        BorderStyleItem(id = 525, iconResId = R.drawable.game26, name = "Game 26"),
        BorderStyleItem(id = 526, iconResId = R.drawable.game27, name = "Game 27"),
        BorderStyleItem(id = 527, iconResId = R.drawable.game28, name = "Game 28"),
        BorderStyleItem(id = 528, iconResId = R.drawable.game29, name = "Game 29"),
        BorderStyleItem(id = 529, iconResId = R.drawable.game30, name = "Game 30"),
        BorderStyleItem(id = 530, iconResId = R.drawable.game31, name = "Game 31"),
        BorderStyleItem(id = 531, iconResId = R.drawable.game32, name = "Game 32"),
        BorderStyleItem(id = 532, iconResId = R.drawable.game33, name = "Game 33"),
        BorderStyleItem(id = 533, iconResId = R.drawable.game34, name = "Game 34"),
        BorderStyleItem(id = 534, iconResId = R.drawable.game35, name = "Game 35"),
        BorderStyleItem(id = 535, iconResId = R.drawable.game36, name = "Game 36"),
        BorderStyleItem(id = 536, iconResId = R.drawable.game37, name = "Game 37")
    )

    private fun trendItems(): List<BorderStyleItem> = listOf(
        BorderStyleItem(id = 600, iconResId = R.drawable.trend1, name = "Trend 1"),
        BorderStyleItem(id = 601, iconResId = R.drawable.trend2, name = "Trend 2"),
        BorderStyleItem(id = 602, iconResId = R.drawable.trend3, name = "Trend 3"),
        BorderStyleItem(id = 603, iconResId = R.drawable.trend4, name = "Trend 4"),
        BorderStyleItem(id = 604, iconResId = R.drawable.trend5, name = "Trend 5"),
        BorderStyleItem(id = 605, iconResId = R.drawable.trend6, name = "Trend 6"),
        BorderStyleItem(id = 606, iconResId = R.drawable.trend7, name = "Trend 7"),
        BorderStyleItem(id = 607, iconResId = R.drawable.trend8, name = "Trend 8"),
        BorderStyleItem(id = 608, iconResId = R.drawable.trend9, name = "Trend 9"),
        BorderStyleItem(id = 609, iconResId = R.drawable.trend10, name = "Trend 10"),
        BorderStyleItem(id = 610, iconResId = R.drawable.trend11, name = "Trend 11"),
        BorderStyleItem(id = 611, iconResId = R.drawable.trend12, name = "Trend 12"),
        BorderStyleItem(id = 612, iconResId = R.drawable.trend13, name = "Trend 13"),
        BorderStyleItem(id = 613, iconResId = R.drawable.trend14, name = "Trend 14"),
        BorderStyleItem(id = 614, iconResId = R.drawable.trend15, name = "Trend 15"),
        BorderStyleItem(id = 615, iconResId = R.drawable.trend16, name = "Trend 16"),
        BorderStyleItem(id = 616, iconResId = R.drawable.trend17, name = "Trend 17"),
        BorderStyleItem(id = 617, iconResId = R.drawable.trend18, name = "Trend 18"),
        BorderStyleItem(id = 618, iconResId = R.drawable.trend19, name = "Trend 19"),
        BorderStyleItem(id = 619, iconResId = R.drawable.trend20, name = "Trend 20"),
        BorderStyleItem(id = 620, iconResId = R.drawable.trend21, name = "Trend 21")
    )

    fun findItemById(id: Int): BorderStyleItem? {
        return categories.values.flatten().firstOrNull { it.id == id }
    }
}
