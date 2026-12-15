package gg.grounds.gui.dialog

import gg.grounds.gui.layout.Rect
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor

/** Java dialog body for a client with the compass bitmap font. */
object GameDialog {
    private val ink = TextColor.color(0x171516)
    private val muted = TextColor.color(0x343238)
    private val gold = TextColor.color(0xffdc67)
    private val modes =
        listOf(
            "fallback",
            "bedwars",
            "duel",
            "getdown",
            "keystone",
            "survivalgames",
            "battlegrounds",
        )

    fun render(model: GameDialogModel): Component {
        require(model.tabs.size <= 3 && model.controls.size <= 3)
        val header = model.detail
        val grid =
            if (header == null) GameGrid.layout(model.cards.size, model.featured, model.pageIndex)
            else GameGrid.detail(model.cards, model.kits, model.pageIndex)
        val tabsTop = if (header == null) 36 else 117 + if (header.goal != null) 18 else 0
        val statusTop = tabsTop + if (model.tabs.isNotEmpty() || header == null) 36 else 0
        val offset = (if (header == null) 0 else statusTop) + if (model.status != null) 18 else 0
        val footer =
            grid.cards.lastOrNull()?.let { it.y + it.height + offset + 9 } ?: (statusTop + 36)
        val pager = if (grid.pageCount > 1 && model.pagination != null) 27 else 0
        val height = footer + pager + (if (model.controls.isEmpty()) 0 else 27) + 9
        val canvas = DialogCanvas(height)
        with(canvas) {
            // Paint every strip from the same line so no later strip can erase a tall panorama.
            for (row in 0 until (height - 45) / 9) {
                compass(0xE100 + row, 3, 36, 189)
                compass(0xE100 + row, 192, 36, 189)
            }
            with(CardDialog) { canvas.frame(height, null) }
            label(model.title, Rect(9, 3, 365, 32), DialogFont.HEADER)
            if (header != null) {
                picture(header, Rect(6, 45, 372, 72), true)
                header.goal?.let { goal(it, 6, 117, 372) }
            }
            model.tabs.forEachIndexed { index, tab ->
                val x = (384 - model.tabs.size * 100) / 2 + index * 100 + 6
                art(
                    if (tab.selected) DialogArt.TAB_SQUARE_SELECTED else DialogArt.TAB_SQUARE,
                    x + 3,
                    tabsTop + 4,
                )
                val icon =
                    when (tab.icon) {
                        DialogIcon.GLOBE -> 0
                        DialogIcon.GENERAL -> 1
                        DialogIcon.REGION -> 2
                        else -> index + if (model.tabs.size == 2) 1 else 0
                    }
                compass(0xE090 + icon, x + 8, tabsTop + 9, 18)
                label(
                    tab.label,
                    Rect(x + 36, tabsTop, 60, 36),
                    DialogFont.LABEL,
                    if (tab.selected) ink else muted,
                    tab.selected,
                    false,
                )
                hit(
                    Rect(x, tabsTop, 94, 36),
                    tab.action.takeUnless { tab.selected },
                    Component.text(tab.label),
                )
            }
            model.status?.let {
                label(it, Rect(7, statusTop, 370, 18), DialogFont.HINT, muted, centered = false)
            }
            if (
                header == null &&
                    grid.pageIndex == 0 &&
                    model.featured > 0 &&
                    model.cards.size > model.featured
            ) {
                model.section?.let {
                    label(it, Rect(6, 198, 372, 18), DialogFont.HINT, muted, centered = false)
                }
            }
            for (bounds in grid.cards) {
                val card = model.cards[bounds.index]
                val rect = Rect(bounds.x, bounds.y + offset, bounds.width, bounds.height)
                if (header == null) picture(card, rect, false)
                else choice(card, rect, model.kits, header.id)
                val tip =
                    Component.text(card.title, gold)
                        .append(
                            (card.hover
                                    ?: listOfNotNull(card.detail, card.play)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "))
                                .takeIf { it.isNotBlank() }
                                ?.let {
                                    Component.newline()
                                        .append(Component.text(it, TextColor.color(0xffffff)))
                                } ?: Component.empty()
                        )
                hit(rect, card.action, tip)
            }
            with(CardDialog) {
                if (pager > 0) canvas.pagination(footer, grid, requireNotNull(model.pagination))
                model.controls.forEachIndexed { index, control ->
                    canvas.control(
                        control,
                        (384 - model.controls.size * 108) / 2 + 6 + index * 108,
                        footer + pager,
                    )
                }
            }
        }
        return canvas.render()
    }

    private fun DialogCanvas.picture(card: GameCard, rect: Rect, header: Boolean) {
        val mode = if (card.id == "duels" || card.id == "queue/duel") "duel" else card.id
        val code = 0xE000 + 16 * modes.indexOf(mode).coerceAtLeast(0)
        val small = rect.height == 54
        if (rect.width == 372) {
            val left = code + if (header) 4 else 2
            compass(left, rect.x, rect.y, 186)
            compass(left + 1, rect.x + 186, rect.y, 186)
        } else compass(code + if (small) 0 else 1, rect.x, rect.y, 183)
        val featured = !small && !header
        if (featured) {
            card.badge?.let {
                val purple = mode == "duel"
                compass(if (purple) 0xE082 else 0xE081, rect.x, rect.y + 9, 122)
                label(
                    it,
                    Rect(rect.x + 18, rect.y + 9, 101, 15),
                    DialogFont.HINT,
                    if (purple) TextColor.color(0xffffff) else ink,
                    true,
                )
            }
            card.goal?.let { goal(it, rect.x, rect.bottom - 18, rect.width) }
        }
        val left = if (small) 39 else 48
        val bottom = rect.bottom - if (featured) 23 else 5
        val width = rect.width - left - 4
        if (!featured || !featuredTitle(card.title, rect.x + left, rect.y + 63, width))
            label(
                card.title,
                Rect(rect.x + left, bottom - 30, width, 16),
                if (DialogFont.HEADER.fit(card.title, 384, true).ink.width <= width)
                    DialogFont.HEADER
                else DialogFont.LABEL,
                bold = true,
                shadow = true,
                centered = false,
            )
        label(
            card.detail,
            Rect(rect.x + left, bottom - 13, width, 13),
            DialogFont.HINT,
            TextColor.color(0xffeed9),
            shadow = true,
            centered = false,
        )
    }

    private fun DialogCanvas.goal(text: String, x: Int, y: Int, width: Int) {
        if (width == 372) {
            compass(0xE084, x, y, 186)
            compass(0xE084, x + 186, y, 186)
        } else compass(0xE083, x, y, 183)
        val description = text.substringBefore("   ")
        val reward = text.substringAfter("   ", "")
        val rewardWidth = DialogFont.HINT.fit(reward, width / 2, false).runs.sumOf { it.advance }
        val available = width - 10 - rewardWidth
        label(reward, Rect(x + width - 5 - rewardWidth, y, rewardWidth, 18), DialogFont.HINT, gold)
        val fraction = description.substringAfterLast(' ')
        val count = fraction.substringBefore('/').toIntOrNull()
        val target = fraction.substringAfter('/', "").toIntOrNull()
        val label = description.substringBeforeLast(' ', "")
        val length = DialogFont.HINT.fit(label, width, false).runs.sumOf { it.advance }
        val total = DialogFont.HINT.fit(description, width, false).runs.sumOf { it.advance }
        if (
            count != null &&
                target != null &&
                target in 1..8 &&
                total + target * 11 + 10 < available
        ) {
            label(label, Rect(x + 5, y, length, 18), DialogFont.HINT, centered = false)
            val start = x + length + 10
            repeat(target) { segment ->
                val color =
                    if (segment < count) TextColor.color(0xbfff45) else TextColor.color(0x171419)
                art(DialogArt.FILL, start + segment * 11, y + 4, color)
            }
            label(
                fraction,
                Rect(start + target * 11 + 3, y, available - length - target * 11 - 8, 18),
                DialogFont.HINT,
                centered = false,
            )
        } else
            label(description, Rect(x + 5, y, available - 3, 18), DialogFont.HINT, centered = false)
    }

    private fun DialogCanvas.choice(card: GameCard, rect: Rect, kits: Boolean, mode: String) {
        tile(rect, DialogArt.CARD, DialogArt.CARD_EDGE)
        val icon =
            when {
                !kits && mode == "bedwars" -> 0
                !kits -> 1
                else ->
                    when (card.id.lowercase().substringAfterLast(':')) {
                        "uhc",
                        "mace" -> 2
                        "pot",
                        "potion" -> 3
                        "axe",
                        "netherite" -> 4
                        "smp" -> 5
                        "bow" -> 6
                        else -> 1
                    }
            }
        compass(0xE0A0 + icon, rect.x + 4, rect.y + 9, 18)
        val width = rect.width - 29 - if (!kits && card.play != null) 104 else 0
        label(
            card.title,
            Rect(rect.x + 26, rect.y + 3, width, 14),
            DialogFont.LABEL,
            ink,
            true,
            false,
        )
        label(
            if (kits)
                listOfNotNull(card.play, card.detail.takeIf { it.isNotBlank() }).joinToString(" · ")
            else card.detail,
            Rect(rect.x + 26, rect.y + 17, width, 13),
            DialogFont.HINT,
            muted,
            centered = false,
        )
        if (!kits && card.play != null) {
            art(DialogArt.CONTROL, rect.right - 103, rect.y + 9)
            label(card.play, Rect(rect.right - 100, rect.y + 9, 90, 18), DialogFont.LABEL)
        }
    }
}
