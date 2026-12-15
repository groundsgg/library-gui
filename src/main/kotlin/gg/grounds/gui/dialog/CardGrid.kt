package gg.grounds.gui.dialog

/** A visible card's absolute index and logical pixel bounds inside the dialog body. */
data class CardBounds(val index: Int, val x: Int, val y: Int, val width: Int, val height: Int)

data class GridLayout(
    val pageIndex: Int,
    val pageCount: Int,
    val firstIndex: Int,
    val cards: List<CardBounds>,
    val rows: Int,
    val bodyHeight: Int,
)

/** Two columns with up to four rows per page. Page indexes are zero-based and clamped. */
object CardGrid {
    const val WIDTH = 384
    const val PAGE_SIZE = 8
    internal const val LINE_HEIGHT = 9
    internal const val CONTENT_TOP = 108
    internal const val ROW_HEIGHT = 36
    internal const val CONTROL_ROW_HEIGHT = 27
    private const val CARD_WIDTH = 183
    private const val GUTTER = 6

    fun layout(count: Int, pageIndex: Int): GridLayout {
        require(count >= 0) { "Card count must be non-negative" }
        val pageCount = if (count == 0) 1 else (count - 1) / PAGE_SIZE + 1
        val page = pageIndex.coerceIn(0, pageCount - 1)
        val first = page * PAGE_SIZE
        val visible = minOf(count - first, PAGE_SIZE)
        val rows = (visible + 1) / 2
        val cards =
            List(visible) { slot ->
                CardBounds(
                    first + slot,
                    GUTTER + slot % 2 * (CARD_WIDTH + GUTTER),
                    CONTENT_TOP + slot / 2 * ROW_HEIGHT,
                    CARD_WIDTH,
                    ROW_HEIGHT,
                )
            }
        val paginationHeight = if (pageCount > 1) CONTROL_ROW_HEIGHT else 0
        val height = CONTENT_TOP + maxOf(1, rows) * ROW_HEIGHT + paginationHeight + LINE_HEIGHT
        return GridLayout(page, pageCount, first, cards, rows, height)
    }
}
