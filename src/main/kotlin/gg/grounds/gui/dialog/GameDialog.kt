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

    /** Check translations against the same bitmap metrics used to paint the dialog. */
    fun fitsLabel(value: String, width: Int, hint: Boolean, bold: Boolean): Boolean {
        val font = if (hint) DialogFont.HINT else DialogFont.LABEL
        return font.fit(value, width, bold).runs.joinToString("") { it.content } == value
    }

    const val SEARCH_WIDTH = 252
    const val SEARCH_INPUT_WIDTH = SEARCH_WIDTH - 24
    // Two 106 px native targets with a 2 px gap place the centres 108 px apart.
    const val SEARCH_BUTTON_WIDTH = 106

    /**
     * The client clips the body at y=118, directly below the action row. The title is outside that
     * clip. Its 30 px neighbour (gap + info icon) centres the complete 252 px frame. E150..E154 and
     * E157 extend the frame from y=110 to y=128 relative to the body.
     */
    fun searchTitle(title: String): Component {
        val width = SEARCH_WIDTH - 30
        val canvas = DialogCanvas(9, interactive = false, lineWidth = width)
        with(canvas) {
            compass(0xE157, 3, 0, 189)
            compass(0xE157, SEARCH_WIDTH - 192, 0, 189)
            compass(0xE150, 0, 0, 3)
            compass(0xE151, SEARCH_WIDTH - 3, 0, 3)
            compass(0xE152, 0, 0, 9)
            for (x in 9 until SEARCH_WIDTH - 9 step 9) compass(0xE153, x, 0, 9)
            compass(0xE154, SEARCH_WIDTH - 9, 0, 9)
            label(title, Rect(0, 0, width, 9), DialogFont.LABEL, shadow = true)
        }
        return canvas.render()
    }

    /** Keep native actions and keyboard focus, with the same faces as the Settings controls. */
    fun searchButton(text: String): Component {
        val width = DialogArt.CONTROL.width
        val canvas = DialogCanvas(9, interactive = false, lineWidth = width)
        with(canvas) {
            // Button text starts six pixels below the top. Cover the native face, including
            // five pixels on either side. The body clip ends exactly at the button bottom.
            for (x in -5..width - 2 step 9) compass(0xE155, x, 0, 9)
            compass(0xE156, 0, 0, width, CardDialog.BUTTON_TINT)
            label(text, Rect(6, 0, width - 12, 9), DialogFont.LABEL, CardDialog.BUTTON_TEXT)
        }
        return canvas.render()
    }

    fun searchPanel(title: String, hint: String): Component {
        // FocusableTextWidget rewraps at the measured width when calculating its height.
        // The last bitmap advances one pixel past its ink. Keep this inside both passes.
        val canvas =
            DialogCanvas(54, interactive = false, lineWidth = SEARCH_WIDTH, horizontalPadding = 1)
        with(canvas) {
            val width = SEARCH_WIDTH
            tile(Rect(3, 9, width - 6, 27), DialogArt.HEADER, DialogArt.HEADER_EDGE)
            tile(Rect(9, 0, width - 18, 9), DialogArt.TOP, DialogArt.TOP_EDGE)
            art(DialogArt.TOP_LEFT, 0, 0)
            art(DialogArt.TOP_RIGHT, width - 9, 0)
            for (row in 0..9) {
                compass(0xE100 + row, 3, 36, 189)
                compass(0xE100 + row, width - 192, 36, 189)
            }
            for (y in 9..45 step 9) {
                art(DialogArt.LEFT, 0, y)
                art(DialogArt.RIGHT, width - 3, y)
            }
            for (base in listOf(0xE130, 0xE132, 0xE134, 0xE136, 0xE140, 0xE142, 0xE144, 0xE146)) {
                compass(base, 0, 45, 3)
                compass(base + 1, width - 3, 45, 3)
            }
            label(title, Rect(9, 3, width - 18, 32), DialogFont.HEADER)
            compass(0xE092, 12, 45, 12)
            label(hint, Rect(31, 45, width - 43, 18), DialogFont.HINT, muted, centered = false)
        }
        return canvas.render()
    }

    fun render(model: GameDialogModel): Component = draw(model, false)

    /** Same canvas and artwork as the live view, with inert targets and pending goal strips. */
    fun loading(model: GameDialogModel): Component = draw(model, true)

    private fun draw(model: GameDialogModel, loading: Boolean): Component {
        require(model.tabs.size <= 3 && model.controls.size <= 3)
        val header = model.detail
        val grid =
            if (header == null) GameGrid.layout(model.cards.size, model.featured, model.pageIndex)
            else GameGrid.detail(model.cards, model.kits, model.pageIndex)
        val pendingGoal = (loading || model.pendingGoals) && header?.id in setOf("bedwars", "duel")
        val overviewPager = header == null && grid.pageCount > 1 && model.pagination != null
        val separatePager = overviewPager && model.clearSearch != null
        val cold = loading && header == null && model.cards.isEmpty()
        val standaloneStatus = header == null && model.search == null && model.cards.isEmpty()
        val tabsTop =
            if (header == null) 36 else 117 + if (header.goal != null || pendingGoal) 18 else 0
        val statusTop =
            if (standaloneStatus) 54
            else tabsTop + if (model.tabs.isNotEmpty() || header == null) 36 else 0
        val offset =
            (if (header == null) 0 else statusTop) +
                when {
                    model.status != null -> 18
                    header != null && model.tabs.isEmpty() -> CardGrid.LINE_HEIGHT
                    else -> 0
                }
        val sectionY = (if (model.featured > 0) 198 else 81) + offset
        val belowSection = if (separatePager) 27 else 0
        val lastBottom = grid.cards.lastOrNull()?.let { it.y + it.height + offset + belowSection }
        val footer =
            when {
                cold -> 342
                standaloneStatus -> statusTop + 36
                header == null && model.search != null ->
                    maxOf(sectionY + 27, (lastBottom ?: 0) + 9)
                else -> lastBottom?.plus(9) ?: (statusTop + 36)
            }
        val pager = if (header != null && model.pagination != null && grid.pageCount > 1) 27 else 0
        val height = footer + pager + (if (model.controls.isEmpty()) 0 else 27) + 9
        val canvas = DialogCanvas(height, interactive = !loading)
        with(canvas) {
            // Paint every strip from the same line so no later strip can erase a tall panorama.
            for (row in 0 until (height - 45) / 9) {
                compass(0xE100 + row, 3, 36, 189)
                compass(0xE100 + row, 192, 36, 189)
            }
            with(CardDialog) { canvas.frame(height, null) }
            label(model.title, Rect(9, 3, 365, 32), DialogFont.HEADER)
            if (cold) {
                for (slot in GameGrid.layout(6, 2, 0).cards) {
                    for (dy in 0 until slot.height step 9) {
                        for (dx in 0 until 180 step 9) {
                            val bar =
                                dy == slot.height - 36 && dx in 9..81 ||
                                    dy == slot.height - 18 && dx in 9..126
                            art(
                                DialogArt.FILL,
                                slot.x + dx,
                                slot.y + dy,
                                TextColor.color(if (bar) 0xbfbfbf else 0xe2e2e2),
                            )
                        }
                    }
                }
            }
            if (header != null) {
                picture(header, Rect(6, 45, 372, 72), true)
                if (pendingGoal) goalSkeleton(6, 117, 372)
                else header.goal?.let { goal(it, 6, 117, 372) }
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
                        DialogIcon.GENERAL -> DialogArt.NAV_SOCIAL
                        DialogIcon.REGION -> DialogArt.NAV_GAMEPLAY
                        else -> DialogArt.GLOBE
                    }
                art(icon, x + 7, tabsTop + 8)
                label(
                    tab.label,
                    Rect(x + 36, tabsTop, 60, 36),
                    DialogFont.LABEL,
                    if (tab.selected) ink else muted,
                    tab.selected,
                    false,
                )
                hit(Rect(x, tabsTop, 94, 36), tab.action.takeUnless { tab.selected })
            }
            model.status?.let {
                if (standaloneStatus) {
                    compass(if (loading) 0xE092 else 0xE0B3, 12, statusTop, if (loading) 12 else 15)
                }
                val start = if (standaloneStatus) 36 else 7
                label(
                    it.replace("…", "..."),
                    Rect(start, statusTop, 377 - start, 18),
                    DialogFont.HINT,
                    muted,
                    centered = false,
                )
            }
            if (header == null) {
                val top = sectionY
                if (overviewPager) {
                    val pages = requireNotNull(model.pagination)
                    if (separatePager) with(CardDialog) { canvas.pagination(top + 18, grid, pages) }
                    else {
                        fun arrow(x: Int, symbol: String, control: DialogControl) {
                            val rect = Rect(x, top, 36, 18)
                            label(
                                symbol,
                                rect,
                                DialogFont.LABEL,
                                if (control.action == null) TextColor.color(0x747474) else ink,
                                true,
                            )
                            hit(rect, control.action)
                        }
                        arrow(148, "<", pages.previous)
                        label(pages.label, Rect(184, top, 74, 18), DialogFont.HINT, muted)
                        arrow(258, ">", pages.next)
                    }
                }
                model.search?.let { control ->
                    val target = Rect(300, top, 78, 18)
                    label(
                        control.label,
                        target.inset(19, 0, 0, 0),
                        DialogFont.HINT,
                        muted,
                        centered = false,
                    )
                    compass(0xE092, target.x + 1, top, 12)
                    hit(target, control.action)
                }
                model.section?.let {
                    model.clearSearch?.let { clear ->
                        with(CardDialog) { canvas.control(clear, 198, top, 18) }
                    }
                    val end =
                        when {
                            model.clearSearch != null -> 192
                            overviewPager -> 148
                            model.search != null -> 294
                            else -> 378
                        }
                    val band = Rect(6, top, end - 6, 18)
                    label(it, band, DialogFont.HINT, muted, centered = false)
                    val start = band.x + DialogFont.HINT.fit(it, band.width, false).ink.width + 6
                    // The pinned Vanilla underscore is a continuous 5x1 stroke. Overlap the
                    // last tile to end exactly at the right edge, even for translated labels.
                    if (start + 5 <= band.right) {
                        for (x in start until band.right step 5) {
                            val left = minOf(x, band.right - 5)
                            label(
                                "_",
                                Rect(left, band.y + 8, 6, 1),
                                DialogFont.HINT,
                                TextColor.color(0xa4a4a4),
                            )
                            label(
                                "_",
                                Rect(left, band.y + 9, 6, 1),
                                DialogFont.HINT,
                                TextColor.color(0xdddddd),
                            )
                        }
                    }
                }
            }
            for (bounds in grid.cards) {
                val card = model.cards[bounds.index]
                val shift = if (bounds.index >= model.featured) belowSection else 0
                val rect = Rect(bounds.x, bounds.y + offset + shift, bounds.width, bounds.height)
                if (header == null) {
                    picture(card, rect, false)
                    if (
                        (loading || model.pendingGoals) &&
                            bounds.index < model.featured &&
                            card.goal == null
                    )
                        goalSkeleton(rect.x, rect.bottom - 18, rect.width)
                } else choice(card, rect, model.kits, header.id, card.id == model.matchedChoice)
                val hint =
                    card.hover
                        ?: listOfNotNull(card.detail, card.play)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                val tip =
                    Component.text()
                        .also { builder ->
                            if (header == null)
                                builder.append(outline(rect, height, card.title, hint))
                            builder.append(Component.text(card.title, gold))
                            if (hint.isNotBlank())
                                builder
                                    .append(Component.newline())
                                    .append(Component.text(hint, TextColor.color(0xffffff)))
                        }
                        .build()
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

    /**
     * Only the illustrated cards use the outline shader. Keep its markers at the tooltip origin.
     */
    private fun outline(rect: Rect, height: Int, title: String, hint: String): Component {
        val shape =
            when {
                rect.width == 372 -> 2
                rect.height == 117 -> if (rect.x == 6) 0 else 1
                else -> if (rect.x == 6) 3 else 4
            }
        // RGB encodes tooltip width (9 bits), card row (6), body rows (6) and shape (3).
        val width =
            listOf(title, hint).maxOf {
                DialogFont.HINT.fit(it, 511, false).runs.sumOf { run -> run.advance }
            }
        require(height / 9 < 64)
        val payload = (width shl 15) or ((rect.y / 9) shl 9) or ((height / 9) shl 3) or shape
        // Eight 2px glyphs. Cancel their advance so the tooltip text stays flush left.
        return Component.text("\uE000\uE001\uE002\uE003\uE004\uE005\uE006\uE007")
            .font(net.kyori.adventure.key.Key.key("grounds", "menu/outline"))
            .color(TextColor.color(payload))
            .shadowColor(net.kyori.adventure.text.format.ShadowColor.none())
            .decoration(net.kyori.adventure.text.format.TextDecoration.BOLD, false)
            .append(
                Component.text("\uF804")
                    .font(net.kyori.adventure.key.Key.key("grounds", "menu/space"))
            )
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
                compass(
                    if (purple) 0xE091 else 0xE090,
                    rect.x + 2,
                    rect.y + 9,
                    if (purple) 13 else 15,
                )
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
        if (!header && (!featured || !featuredTitle(card.title, rect.x + left, rect.y + 63, width)))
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
            Rect(
                rect.x + left,
                if (header) rect.y + 26 else bottom - 13,
                width,
                if (header) 36 else 13,
            ),
            DialogFont.HINT,
            TextColor.color(0xffeed9),
            shadow = true,
            centered = false,
        )
    }

    private fun DialogCanvas.goalSkeleton(x: Int, y: Int, width: Int) {
        goalBackground(x, y, width)
        // Muted bars reserve the description, progress and XP without implying a value.
        for ((start, tiles) in listOf(6 to 4, 48 to 3, (width - 42) to 4)) {
            repeat(tiles) {
                art(DialogArt.FILL, x + start + it * 9, y + 4, TextColor.color(0x786c77))
            }
        }
    }

    private fun DialogCanvas.goalBackground(x: Int, y: Int, width: Int) {
        if (width == 372) {
            compass(0xE084, x, y, 186)
            compass(0xE084, x + 186, y, 186)
        } else compass(0xE083, x, y, 183)
    }

    private fun DialogCanvas.goal(text: String, x: Int, y: Int, width: Int) {
        goalBackground(x, y, width)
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

    private fun DialogCanvas.choice(
        card: GameCard,
        rect: Rect,
        kits: Boolean,
        mode: String,
        matched: Boolean,
    ) {
        tile(rect, DialogArt.CARD, DialogArt.CARD_EDGE)
        if (matched) {
            for (dy in 0..18 step 9) art(DialogArt.FILL_EDGE, rect.x + 1, rect.y + dy + 2, gold)
        }
        // Bitmap advance uses the rightmost opaque column of each 16px Vanilla texture.
        val (code, widthPx) =
            when {
                !kits && mode == "bedwars" -> 0xE0A0 to 16
                !kits && mode == "getdown" -> 0xE0B0 to 15
                !kits && mode == "keystone" -> 0xE0B1 to 16
                !kits && mode == "survivalgames" -> 0xE0B2 to 15
                !kits -> 0xE0A1 to 16
                else ->
                    when (card.id.lowercase().substringAfterLast(':')) {
                        "vanilla" -> 0xE0A9 to 16
                        "uhc" -> 0xE0A2 to 14
                        "pot",
                        "potion" -> 0xE0A3 to 13
                        "axe" -> 0xE0A4 to 14
                        "smp" -> 0xE0A5 to 15
                        "bow" -> 0xE0A6 to 16
                        "mace" -> 0xE0A7 to 16
                        "netherite" -> 0xE0A8 to 16
                        else -> 0xE0A1 to 16
                    }
            }
        if (code == 0xE0A3) compass(0xE0AA, rect.x + 5, rect.y + 9, 12, TextColor.color(0xe83e63))
        compass(code, rect.x + 5, rect.y + 9, widthPx)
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
            if (kits) card.play ?: card.detail else card.detail,
            Rect(rect.x + 26, rect.y + 17, width, 13),
            DialogFont.HINT,
            muted,
            centered = false,
        )
        if (!kits && card.play != null) {
            val face = Rect(rect.right - 103, rect.y + 7, 96, 18)
            if (card.action != null) art(DialogArt.CONTROL, face.x, face.y, CardDialog.BUTTON_TINT)
            label(
                card.play,
                face.inset(3, 0, 3, 0),
                DialogFont.LABEL,
                if (card.action == null) muted else CardDialog.BUTTON_TEXT,
            )
        }
    }
}
