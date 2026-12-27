package gg.grounds.gui.dialog

import net.kyori.adventure.text.event.ClickEvent

data class GameDialogModel(
    val title: String,
    val tabs: List<DialogTab>,
    val cards: List<GameCard>,
    val featured: Int = 0,
    val pageIndex: Int = 0,
    val detail: GameCard? = null,
    val kits: Boolean = false,
    val status: String? = null,
    val pagination: DialogPagination? = null,
    val controls: List<DialogControl> = emptyList(),
    val section: String? = null,
    val search: DialogControl? = null,
    val clearSearch: DialogControl? = null,
    val pendingGoals: Boolean = false,
    val matchedChoice: String? = null,
    val queueChoice: String? = null,
)

data class GameCard(
    val id: String,
    val title: String,
    val detail: String = "",
    val action: ClickEvent<*>? = null,
    val badge: String? = null,
    val goal: String? = null,
    val play: String? = null,
    val hover: String? = null,
)

/** Coordinates use whole nine-pixel dialog lines for all clickable regions. */
object GameGrid {
    private const val TOP = 81
    private const val FEATURE_HEIGHT = 117
    private const val SECTION_GAP = CardGrid.LINE_HEIGHT

    internal fun sectionTop(featured: Int) =
        TOP + if (featured > 0) FEATURE_HEIGHT + SECTION_GAP else 0

    private fun listTop(featured: Int) = sectionTop(featured) + CardGrid.HEADING_HEIGHT

    fun layout(count: Int, featured: Int, page: Int): GridLayout {
        require(count >= 0 && featured in 0..2)
        val large = minOf(count, featured)
        val capacity = if (large > 0) 4 else 6
        val pages = maxOf(1, (count - large + capacity - 1) / capacity)
        val current = page.coerceIn(0, pages - 1)
        val first = current * capacity
        val highlights = large
        val cards =
            List(minOf(count - first, highlights + capacity)) { slot ->
                if (count == 1 && large == 0) CardBounds(0, 6, listTop(large), 372, FEATURE_HEIGHT)
                else if (slot < highlights)
                    CardBounds(
                        slot,
                        CardGrid.GUTTER + slot * CardGrid.COLUMN_STEP,
                        TOP,
                        if (highlights == 1) 372 else 183,
                        FEATURE_HEIGHT,
                    )
                else {
                    val pos = slot - highlights
                    CardBounds(
                        first + slot,
                        CardGrid.GUTTER + pos % 2 * CardGrid.COLUMN_STEP,
                        listTop(large) + pos / 2 * 63,
                        183,
                        54,
                    )
                }
            }
        return grid(current, pages, first, cards, listTop(large) + (capacity / 2 - 1) * 63 + 54)
    }

    /** Detail coordinates are relative to the bottom of the optional goal, tabs and status. */
    fun detail(cards: List<GameCard>, kits: Boolean, page: Int): GridLayout {
        val columns =
            when {
                !kits -> 1
                cards.any { DialogFont.LABEL.fit(it.title, 384, true).ink.width > 85 } -> 2
                else -> 3
            }
        val capacity = columns * 3
        val pages = maxOf(1, (cards.size + capacity - 1) / capacity)
        val current = page.coerceIn(0, pages - 1)
        val first = current * capacity
        val step = 378 / columns
        val bounds =
            List(minOf(capacity, cards.size - first)) { slot ->
                CardBounds(
                    first + slot,
                    6 + slot % columns * step,
                    slot / columns * CardGrid.ROW_STEP,
                    step - CardGrid.GUTTER,
                    CardGrid.ROW_HEIGHT,
                )
            }
        return grid(current, pages, first, bounds, 2 * CardGrid.ROW_STEP + CardGrid.ROW_HEIGHT)
    }

    private fun grid(page: Int, pages: Int, first: Int, cards: List<CardBounds>, fullBottom: Int) =
        GridLayout(
            page,
            pages,
            first,
            cards,
            cards.distinctBy { it.y }.size,
            if (pages > 1) fullBottom + 18 + 27
            else (cards.lastOrNull()?.let { it.y + it.height } ?: 72) + 18,
        )
}
