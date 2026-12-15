package gg.grounds.gui.dialog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CardGridTest {
    @Test
    fun `page geometry follows occupied rows`() {
        val cases =
            listOf(
                Case(0, 0, 1, 0, 0, 153),
                Case(1, 0, 1, 1, 1, 153),
                Case(2, 0, 1, 2, 1, 153),
                Case(3, 0, 1, 3, 2, 189),
                Case(8, 0, 1, 8, 4, 261),
                Case(9, 0, 2, 8, 4, 288),
                Case(9, 1, 2, 1, 1, 180),
                Case(16, 1, 2, 8, 4, 288),
                Case(17, 2, 3, 1, 1, 180),
                Case(101, 12, 13, 5, 3, 252),
            )

        for ((count, page, pages, visible, rows, height) in cases) {
            val result = CardGrid.layout(count, page)
            assertEquals(pages, result.pageCount, "page count for $count")
            assertEquals(rows, result.rows, "rows for $count on page $page")
            assertEquals(height, result.bodyHeight, "height for $count on page $page")
            assertEquals(
                (page * 8 until page * 8 + visible).toList(),
                result.cards.map { it.index },
            )
        }
    }

    @Test
    fun `cards use distinct line-aligned hitboxes in reading order`() {
        val (left, right, last) = CardGrid.layout(3, 0).cards
        assertEquals(CardBounds(0, 6, 108, 183, 36), left)
        assertEquals(CardBounds(1, 195, 108, 183, 36), right)
        assertEquals(CardBounds(2, 6, 144, 183, 36), last)
        assertTrue(left.x + left.width < right.x)
        assertTrue(listOf(left, right, last).all { it.y % 9 == 0 && it.height % 9 == 0 })
    }

    @Test
    fun `out of range requests show the nearest valid page`() {
        assertEquals(0, CardGrid.layout(0, Int.MAX_VALUE).pageIndex)
        assertEquals(0, CardGrid.layout(17, Int.MIN_VALUE).pageIndex)
        assertEquals(2, CardGrid.layout(17, Int.MAX_VALUE).pageIndex)
        assertEquals(16, CardGrid.layout(17, Int.MAX_VALUE).firstIndex)
        assertFailsWith<IllegalArgumentException> { CardGrid.layout(-1, 0) }
    }

    private data class Case(
        val count: Int,
        val page: Int,
        val pages: Int,
        val visible: Int,
        val rows: Int,
        val height: Int,
    )
}
