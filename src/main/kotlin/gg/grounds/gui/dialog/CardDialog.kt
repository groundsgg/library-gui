package gg.grounds.gui.dialog

import gg.grounds.gui.layout.Rect
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor

/**
 * Content and actions for a Java dialog body. Callers own dialog delivery and action validation.
 */
data class DialogModel(
    val title: String,
    val tabs: List<DialogTab>,
    val cards: List<DialogCard>,
    val pageIndex: Int = 0,
    val status: DialogStatus? = null,
    val pagination: DialogPagination? = null,
    /** Supply this only when the host does not provide a native Done button. */
    val done: DialogControl? = null,
)

data class DialogTab(
    val label: String,
    val selected: Boolean,
    val action: ClickEvent<*>? = null,
    val icon: DialogIcon? = null,
)

data class DialogCard(
    val title: String,
    val detail: String,
    val selected: Boolean = false,
    val action: ClickEvent<*>? = null,
    val icon: DialogIcon? = null,
)

enum class DialogIcon {
    GENERAL,
    REGION,
}

data class DialogStatus(val message: String, val retry: DialogControl? = null)

data class DialogPagination(val label: String, val previous: DialogControl, val next: DialogControl)

/** A localized control with an optional click action. */
data class DialogControl(val label: String, val action: ClickEvent<*>? = null)

/** Uses the published Settings fonts in the Grounds menu resource pack. */
object CardDialog {
    private const val WIDTH = CardGrid.WIDTH
    private const val FRAME_WIDTH = WIDTH - 1
    private const val LINE = CardGrid.LINE_HEIGHT
    private val INK = TextColor.color(0x101010)
    private val MUTED = TextColor.color(0x404040)
    private val DISABLED = TextColor.color(0x666666)
    private val DIMMED_ART = TextColor.color(0xB0B0B0)

    fun render(model: DialogModel): Component {
        require(model.tabs.size <= 2) { "Card dialogs support up to two tabs" }
        val grid = CardGrid.layout(model.cards.size, model.pageIndex)
        val showPager = grid.pageCount > 1 && model.pagination != null
        val statusHeight =
            if (model.status != null && grid.cards.isNotEmpty()) CardGrid.ROW_HEIGHT else 0
        val pagerHeight = if (grid.pageCount > 1 && !showPager) -CardGrid.CONTROL_ROW_HEIGHT else 0
        val doneHeight = if (model.done == null) 0 else CardGrid.CONTROL_ROW_HEIGHT
        val height = grid.bodyHeight + statusHeight + pagerHeight + doneHeight
        val canvas = DialogCanvas(height)

        canvas.frame(height, model.tabs.isNotEmpty())
        canvas.label(model.title, Rect(9, 3, FRAME_WIDTH - 18, 32), DialogFont.HEADER)
        canvas.tabs(model.tabs)

        val contentTop = CardGrid.CONTENT_TOP + statusHeight
        val cards =
            grid.cards.map { card ->
                Rect(card.x, card.y + statusHeight, card.width, card.height) to
                    model.cards[card.index]
            }
        canvas.contentBackground(height - LINE, cards.map { it.first })
        model.status?.let { canvas.status(it, CardGrid.CONTENT_TOP) }
        cards.forEach { (rect, card) -> canvas.card(rect, card) }

        var footer = contentTop + maxOf(grid.rows, 1) * CardGrid.ROW_HEIGHT
        if (showPager) {
            canvas.pagination(footer, grid, requireNotNull(model.pagination))
            footer += CardGrid.CONTROL_ROW_HEIGHT
        }
        model.done?.let { canvas.control(it, WIDTH / 2 - 48, footer) }
        return canvas.render()
    }

    private fun DialogCanvas.frame(height: Int, tabs: Boolean) {
        tile(Rect(3, LINE, FRAME_WIDTH - 6, 27), DialogArt.HEADER, DialogArt.HEADER_EDGE)
        if (tabs) {
            tile(Rect(0, 36, FRAME_WIDTH, 72), DialogArt.NAVIGATION, DialogArt.NAVIGATION_EDGE)
        } else {
            tile(Rect(0, 36, FRAME_WIDTH, 72), DialogArt.FILL, DialogArt.FILL_EDGE)
        }
        tile(Rect(9, 0, FRAME_WIDTH - 18, LINE), DialogArt.TOP, DialogArt.TOP_EDGE)
        tile(
            Rect(9, height - LINE, FRAME_WIDTH - 18, LINE),
            DialogArt.BOTTOM,
            DialogArt.BOTTOM_EDGE,
        )
        for (y in LINE until height - LINE step LINE) {
            art(DialogArt.LEFT, 0, y)
            art(DialogArt.RIGHT, FRAME_WIDTH - 3, y)
        }
        art(DialogArt.TOP_LEFT, 0, 0)
        art(DialogArt.TOP_RIGHT, FRAME_WIDTH - 9, 0)
        art(DialogArt.BOTTOM_LEFT, 0, height - LINE)
        art(DialogArt.BOTTOM_RIGHT, FRAME_WIDTH - 9, height - LINE)
    }

    private fun DialogCanvas.contentBackground(bottom: Int, cards: List<Rect>) {
        // Leave the card pixels to their taller tiles. A later body line must not overpaint them.
        for (y in CardGrid.CONTENT_TOP until bottom step LINE) {
            var left = 3
            for (card in cards.filter { y in it.y until it.bottom }) {
                tile(Rect(left, y, card.x - left, LINE), DialogArt.FILL, DialogArt.FILL_EDGE)
                left = card.right
            }
            tile(Rect(left, y, FRAME_WIDTH - 3 - left, LINE), DialogArt.FILL, DialogArt.FILL_EDGE)
        }
    }

    private fun DialogCanvas.tabs(tabs: List<DialogTab>) {
        if (tabs.isEmpty()) return
        val start = (WIDTH - (tabs.size * 144 + (tabs.size - 1) * 9)) / 2
        for ((index, tab) in tabs.withIndex()) {
            val x = start + index * 153
            val action = tab.action.takeUnless { tab.selected }
            val icon = tab.icon
            val rect = Rect(x, if (icon == null) 54 else 45, 144, if (icon == null) 18 else 36)
            val textBounds =
                if (icon == null) {
                    val sprite = if (tab.selected) DialogArt.TAB_SELECTED else DialogArt.TAB
                    art(sprite, x, rect.y)
                    rect.inset(6, 0, 6, 0)
                } else {
                    val square =
                        if (tab.selected) DialogArt.TAB_SQUARE_SELECTED else DialogArt.TAB_SQUARE
                    art(square, x + 7, rect.y + 4)
                    art(DialogArt.navigationIcon(icon), x + 11, rect.y + 8)
                    rect.inset(42, 0, 6, 0)
                }
            val color = if (icon == null) INK else NamedTextColor.WHITE
            label(tab.label, textBounds, DialogFont.LABEL, color, bold = tab.selected)
            hit(rect, action)
        }
    }

    private fun DialogCanvas.card(rect: Rect, card: DialogCard) {
        tile(rect, DialogArt.CARD, DialogArt.CARD_EDGE)
        val icon = card.icon
        var left = rect.x + 8
        if (icon != null) {
            art(DialogArt.cardIcon(icon), left, rect.y + 3)
            left += 30
        }
        val right = rect.right - if (card.selected) 24 else 8
        val title = Rect(left, rect.y + 3, right - left, 13)
        val detail = Rect(left, rect.y + 17, right - left, 13)
        label(card.title, title, DialogFont.LABEL, INK, bold = true, centered = false)
        label(card.detail, detail, DialogFont.HINT, MUTED, centered = false)
        if (card.selected) art(DialogArt.CHECK, rect.right - 15, rect.y + 12, INK)
        else hit(rect, card.action)
    }

    private fun DialogCanvas.status(status: DialogStatus, y: Int) {
        val retry = status.retry
        val textHeight = if (retry == null) CardGrid.ROW_HEIGHT else 18
        label(status.message, Rect(12, y, WIDTH - 24, textHeight), DialogFont.HINT, INK)
        retry?.let { control(it, WIDTH / 2 - 48, y + 18) }
    }

    private fun DialogCanvas.pagination(y: Int, grid: GridLayout, pagination: DialogPagination) {
        val previous =
            pagination.previous.copy(
                action = pagination.previous.action.takeIf { grid.pageIndex > 0 }
            )
        val next =
            pagination.next.copy(
                action = pagination.next.action.takeIf { grid.pageIndex < grid.pageCount - 1 }
            )
        control(previous, 42, y)
        label(pagination.label, Rect(144, y, 96, 18), DialogFont.HINT, MUTED)
        control(next, WIDTH - 42 - 96, y)
    }

    private fun DialogCanvas.control(control: DialogControl, x: Int, y: Int) {
        val rect = Rect(x, y, 96, 18)
        val enabled = control.action != null
        art(DialogArt.CONTROL, x, y, if (enabled) NamedTextColor.WHITE else DIMMED_ART)
        label(
            control.label,
            rect.inset(6, 0, 6, 0),
            DialogFont.LABEL,
            if (enabled) INK else DISABLED,
        )
        hit(rect, control.action)
    }
}
