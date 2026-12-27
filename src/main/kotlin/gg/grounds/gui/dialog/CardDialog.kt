package gg.grounds.gui.dialog

import gg.grounds.gui.layout.Rect
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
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
    /** Reserve all card rows and the pager across tabs, refreshes and partial pages. */
    val reserveFullPage: Boolean = false,
)

data class DialogNavigation(val close: DialogControl, val back: DialogControl? = null)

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
    val ticket: TicketStamp? = null,
)

enum class TicketStamp {
    LOBBY,
    EUROPE,
    NORTH_AMERICA,
    ASIA,
    SOUTH_AMERICA,
    AFRICA,
    OCEANIA,
    OTHER,
}

enum class DialogIcon {
    GENERAL,
    REGION,
    LOBBY,
    GLOBE,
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
    private val MUTED = TextColor.color(0x333333)
    private val DISABLED = TextColor.color(0x505050)
    internal val BUTTON_TINT = TextColor.color(0xDADADA)
    internal val BUTTON_TEXT = TextColor.color(0xF3F0EA)

    fun render(model: DialogModel, navigation: DialogNavigation? = null): Component =
        render(model, null, navigation)

    fun renderLobbies(
        model: DialogModel,
        numbers: List<Int>,
        navigation: DialogNavigation? = null,
    ): Component {
        require(numbers.size == model.cards.size)
        return render(model, numbers, navigation)
    }

    private fun render(
        model: DialogModel,
        numbers: List<Int>?,
        navigation: DialogNavigation?,
    ): Component {
        require(model.tabs.size <= 2) { "Card dialogs support up to two tabs" }
        val grid = CardGrid.layout(model.cards.size, model.pageIndex)
        val showPager = grid.pageCount > 1 && model.pagination != null
        val statusHeight =
            if (model.status != null && grid.cards.isNotEmpty()) CardGrid.ROW_HEIGHT else 0
        val compact = numbers != null && model.tabs.size == 1
        val start = if (compact) 45 + CardGrid.HEADING_HEIGHT else CardGrid.CONTENT_TOP
        val contentTop = start + statusHeight
        val gap = if (numbers == null) 0 else LINE
        val contentBottom = contentTop + maxOf(grid.rows, 1) * (CardGrid.ROW_HEIGHT + gap) - gap
        val footerTop =
            if (model.reserveFullPage)
                maxOf(
                    contentBottom,
                    start + CardGrid.PAGE_SIZE / 2 * (CardGrid.ROW_HEIGHT + gap) - gap,
                )
            else contentBottom
        val pagerHeight = if (showPager || model.reserveFullPage) CardGrid.CONTROL_ROW_HEIGHT else 0
        val doneHeight = if (model.done == null) 0 else CardGrid.CONTROL_ROW_HEIGHT
        val height = footerTop + pagerHeight + doneHeight + LINE
        val canvas = DialogCanvas(height)

        canvas.frame(height, if (compact) null else model.tabs.isNotEmpty())
        canvas.titleBar(model.title, navigation)
        if (compact) {
            // Paint all background strips before the heading spans the next text line.
            repeat((start - 36) / LINE) { row ->
                canvas.compass(0xE100 + row, 3, 36, 189)
                canvas.compass(0xE100 + row, 192, 36, 189)
            }
            with(HubDialog) {
                canvas.heading(model.tabs.single().label, 45, 378, aboveCards = true)
            }
        } else canvas.tabs(model.tabs)

        val cards =
            grid.cards.map { card ->
                Rect(
                    card.x,
                    card.y - CardGrid.CONTENT_TOP +
                        contentTop +
                        (card.index % CardGrid.PAGE_SIZE / 2) * gap,
                    card.width,
                    card.height,
                ) to model.cards[card.index]
            }
        // Minecraft paints the body line by line. Anchor the whole background of each
        // control row before its text, so later lines cannot erase the lower pixels.
        val statusTop =
            if (cards.isEmpty()) {
                val padding = (footerTop - start - CardGrid.ROW_HEIGHT) / 2
                // Keep the entire status on one tall tile so later lines cannot cover its text.
                for (top in listOf(start, footerTop - padding)) {
                    canvas.tile(
                        Rect(3, top, FRAME_WIDTH - 6, padding),
                        DialogArt.FILL,
                        DialogArt.FILL_EDGE,
                    )
                }
                start + padding
            } else start
        if (numbers != null && cards.isNotEmpty() && contentBottom < footerTop) {
            canvas.tile(
                Rect(3, contentBottom, FRAME_WIDTH - 6, footerTop - contentBottom),
                DialogArt.FILL,
                DialogArt.FILL_EDGE,
            )
        } else if (cards.isNotEmpty() && contentBottom < footerTop) {
            canvas.tile(
                Rect(3, contentBottom, FRAME_WIDTH - 6, footerTop - contentBottom),
                DialogArt.STATUS_FILL,
                DialogArt.STATUS_EDGE,
            )
        }
        canvas.contentBackground(cards.map { it.first })
        if (model.status != null || cards.isEmpty()) {
            canvas.tile(
                Rect(3, statusTop, FRAME_WIDTH - 6, CardGrid.ROW_HEIGHT),
                DialogArt.STATUS_FILL,
                DialogArt.STATUS_EDGE,
            )
        }
        if (footerTop < height - LINE) {
            canvas.tile(
                Rect(3, footerTop, FRAME_WIDTH - 6, height - LINE - footerTop),
                DialogArt.FOOTER_FILL,
                DialogArt.FOOTER_EDGE,
            )
        }
        model.status?.let { canvas.status(it, statusTop) }
        cards.forEachIndexed { slot, (rect, card) ->
            if (numbers == null) canvas.card(rect, card)
            else
                HubDialog.world(
                    canvas,
                    rect,
                    card,
                    numbers[grid.cards[slot].index] - 1,
                    DialogArt.CLOCK,
                )
        }

        if (showPager) {
            canvas.pagination(
                footerTop,
                grid,
                requireNotNull(model.pagination),
                exact = numbers != null,
            )
        }
        model.done?.let { canvas.control(it, WIDTH / 2 - 48, footerTop + pagerHeight) }
        return canvas.render()
    }

    fun renderMap(
        model: DialogModel,
        map: Component,
        navigation: DialogNavigation? = null,
    ): Component {
        val header = DialogCanvas(CardGrid.CONTENT_TOP)
        header.frame(CardGrid.CONTENT_TOP, true, bottom = false)
        header.titleBar(model.title, navigation)
        header.tabs(model.tabs)
        return header.render().append(Component.newline()).append(map)
    }

    internal fun DialogCanvas.frame(height: Int, tabs: Boolean?, bottom: Boolean = true) {
        tile(Rect(3, LINE, FRAME_WIDTH - 6, 27), DialogArt.HEADER, DialogArt.HEADER_EDGE)
        if (tabs == true) {
            tile(Rect(0, 36, FRAME_WIDTH, 72), DialogArt.NAVIGATION, DialogArt.NAVIGATION_EDGE)
        } else if (tabs == false) {
            tile(Rect(0, 36, FRAME_WIDTH, 72), DialogArt.FILL, DialogArt.FILL_EDGE)
        }
        tile(Rect(9, 0, FRAME_WIDTH - 18, LINE), DialogArt.TOP, DialogArt.TOP_EDGE)
        if (bottom)
            tile(
                Rect(9, height - LINE, FRAME_WIDTH - 18, LINE),
                DialogArt.BOTTOM,
                DialogArt.BOTTOM_EDGE,
            )
        for (y in LINE until (if (bottom) height - LINE else height) step LINE) {
            art(DialogArt.LEFT, 0, y)
            art(DialogArt.RIGHT, FRAME_WIDTH - 3, y)
        }
        art(DialogArt.TOP_LEFT, 0, 0)
        art(DialogArt.TOP_RIGHT, FRAME_WIDTH - 9, 0)
        if (!bottom) return
        art(DialogArt.BOTTOM_LEFT, 0, height - LINE)
        art(DialogArt.BOTTOM_RIGHT, FRAME_WIDTH - 9, height - LINE)
    }

    private fun DialogCanvas.contentBackground(cards: List<Rect>) {
        if (cards.isEmpty()) return
        // Leave the card pixels to their taller tiles. A later body line must not overpaint them.
        for (y in cards.first().y until cards.last().bottom step LINE) {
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
        val width = if (tabs.all { it.icon != null }) 108 else 144
        val start = (WIDTH - (tabs.size * width + (tabs.size - 1) * 10)) / 2
        for ((index, tab) in tabs.withIndex()) {
            val x = start + index * (width + 10)
            val action = tab.action.takeUnless { tab.selected }
            val icon = tab.icon
            val rect = Rect(x, if (icon == null) 63 else 45, width, if (icon == null) 18 else 54)
            val selector = icon == DialogIcon.LOBBY || icon == DialogIcon.GLOBE
            val top = if (selector) rect.y else rect.y + 5
            val textBounds =
                if (icon == null) {
                    val sprite = if (tab.selected) DialogArt.TAB_SELECTED else DialogArt.TAB
                    art(sprite, x, rect.y)
                    rect.inset(6, 0, 6, 0)
                } else {
                    val square =
                        if (tab.selected) DialogArt.TAB_SQUARE_SELECTED else DialogArt.TAB_SQUARE
                    art(square, rect.centredX(28), top)
                    art(DialogArt.navigationIcon(icon), rect.centredX(20), top + 4)
                    rect.inset(4, 36, 4, 0)
                }
            val color = if (tab.selected) INK else MUTED
            label(tab.label, textBounds, DialogFont.LABEL, color, bold = tab.selected)
            if (selector) {
                controlHit(Rect(rect.centredX(28), top, 28, 28), action)
                continue
            }
            controlHit(
                rect,
                if (icon == null) rect else Rect(rect.centredX(28), rect.y + 5, 28, 28),
                action,
            )
        }
    }

    private fun DialogCanvas.card(rect: Rect, card: DialogCard) {
        val ticket = card.ticket
        val currentLobby = ticket == TicketStamp.LOBBY && card.selected
        val wideTicket =
            currentLobby &&
                DialogFont.HINT.fit(card.detail, rect.width, false).runs.sumOf { it.advance } >
                    rect.width - 54
        if (ticket == null) {
            tile(rect, DialogArt.CARD, DialogArt.CARD_EDGE)
        } else {
            val paper =
                when {
                    wideTicket -> DialogArt.CURRENT_LOBBY
                    card.selected -> DialogArt.CURRENT_TICKET
                    else -> DialogArt.TICKET
                }
            art(paper, rect.x, rect.y)
            val stamp =
                when (ticket) {
                    TicketStamp.LOBBY -> if (card.selected) null else DialogArt.CLOCK
                    TicketStamp.EUROPE -> DialogArt.EUROPE
                    TicketStamp.NORTH_AMERICA -> DialogArt.NORTH_AMERICA
                    TicketStamp.ASIA -> DialogArt.ASIA
                    TicketStamp.SOUTH_AMERICA -> DialogArt.SOUTH_AMERICA
                    TicketStamp.AFRICA -> DialogArt.AFRICA
                    TicketStamp.OCEANIA -> DialogArt.OCEANIA
                    TicketStamp.OTHER -> DialogArt.NAV_REGION
                }
            if (stamp != null) {
                val tint =
                    if (ticket == TicketStamp.LOBBY || ticket == TicketStamp.OTHER)
                        TextColor.color(0xffffff)
                    else TextColor.color(0x865f57)
                art(
                    stamp,
                    rect.right - 21 - stamp.width / 2,
                    rect.y + (31 - stamp.height) / 2,
                    tint,
                )
            }
        }
        val icon = card.icon
        var left = rect.x + 8
        if (icon != null) {
            art(DialogArt.cardIcon(icon), left, rect.y + 3)
            left += 30
        }
        val right =
            rect.right -
                when {
                    wideTicket -> 23
                    ticket != null -> 46
                    card.selected -> 24
                    else -> 8
                }
        val titleRight =
            if (card.selected && ticket != null && !currentLobby) rect.right - 70 else right
        val boldTitle =
            titleRight == right ||
                DialogFont.LABEL.fit(card.title, rect.width, true).runs.sumOf { it.advance } <=
                    titleRight - left
        val title = Rect(left, rect.y + 3, titleRight - left, 13)
        val detail = Rect(left, rect.y + if (ticket == null) 17 else 16, right - left, 13)
        label(
            card.title,
            title,
            DialogFont.LABEL,
            if (ticket == null) INK else TextColor.color(0x3d2c19),
            bold = boldTitle,
            centered = false,
        )
        label(
            card.detail,
            detail,
            DialogFont.HINT,
            if (ticket == null) MUTED else TextColor.color(0x5d4931),
            centered = false,
        )
        if (card.selected) {
            val inset =
                when {
                    ticket == null || wideTicket -> 15
                    currentLobby -> 24
                    else -> 61
                }
            val checkX = rect.right - inset
            if (ticket != null) {
                val seal = DialogArt.TICKET_SEAL
                art(seal, checkX + (DialogArt.CHECK.width - seal.width) / 2, rect.y + 7)
            }
            art(DialogArt.CHECK, checkX, rect.y + 12)
        } else hit(rect, card.action)
    }

    private fun DialogCanvas.status(status: DialogStatus, y: Int) {
        val retry = status.retry
        val textHeight = if (retry == null) CardGrid.ROW_HEIGHT else 18
        // Vanilla ellipsis ignores the vertical offset of the menu font.
        label(
            status.message.replace("…", "..."),
            Rect(12, y, WIDTH - 24, textHeight),
            DialogFont.HINT,
            INK,
        )
        retry?.let { control(it, WIDTH / 2 - 48, y + 18) }
    }

    internal fun DialogCanvas.pagination(
        y: Int,
        grid: GridLayout,
        pagination: DialogPagination,
        exact: Boolean = false,
    ) {
        val previous =
            pagination.previous.copy(
                action = pagination.previous.action.takeIf { grid.pageIndex > 0 }
            )
        val next =
            pagination.next.copy(
                action = pagination.next.action.takeIf { grid.pageIndex < grid.pageCount - 1 }
            )
        val rowHeight = if (exact) DialogArt.CONTROL.height else CardGrid.CONTROL_ROW_HEIGHT
        val top = if (exact) y + LINE else y
        control(previous, CardGrid.PREVIOUS_X, top, rowHeight)
        label(pagination.label, controlFace(144, top, rowHeight), DialogFont.HINT, MUTED)
        control(next, CardGrid.NEXT_X, top, rowHeight)
    }

    private fun controlFace(x: Int, y: Int, rowHeight: Int): Rect {
        val face = DialogArt.CONTROL
        return Rect(x, y + (rowHeight - face.height + 1) / 2, face.width, face.height)
    }

    internal fun DialogCanvas.control(
        control: DialogControl,
        x: Int,
        y: Int,
        rowHeight: Int = DialogArt.CONTROL.height,
        labelOffset: Int = 0,
        faceOffset: Int = 0,
    ) {
        val rect = controlFace(x, y, rowHeight).offset(0, faceOffset)
        val enabled = control.action != null
        if (enabled) art(DialogArt.CONTROL, x, rect.y, BUTTON_TINT)
        label(
            control.label,
            rect.inset(6, 0, 6, 0).offset(0, labelOffset),
            DialogFont.LABEL,
            if (enabled) BUTTON_TEXT else DISABLED,
        )
        // Minecraft resolves clicks in whole nine-pixel lines, including both edges of the face.
        controlHit(Rect(x, y, rect.width, rowHeight), rect, control.action)
    }
}
