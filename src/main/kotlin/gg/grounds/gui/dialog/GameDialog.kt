package gg.grounds.gui.dialog

import gg.grounds.gui.layout.Rect
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor

/** Java dialog body for a client with the compass bitmap font. */
object GameDialog {
    private val ink = TextColor.color(0x171516)
    private val muted = TextColor.color(0x343238)
    private val gold = TextColor.color(0xffdc67)
    internal val modes =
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
    fun searchTitle(title: String, background: DialogBackdrop? = null): Component {
        val width =
            SEARCH_WIDTH - 30 + if (background == null) 0 else (CardGrid.WIDTH - SEARCH_WIDTH) / 2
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
        if (background != null) {
            val shifted =
                canvas.render().children().map { c ->
                    if (c.font()?.value() == "menu/compass")
                        c.font(net.kyori.adventure.key.Key.key("grounds", "popup/footer"))
                    else c
                }
            return background.beforeInput().append(Component.empty().children(shifted))
        }
        return canvas.render()
    }

    /** Leave the native face visible so Minecraft can draw hover and keyboard focus. */
    fun searchButton(text: String): Component {
        val width = DialogArt.CONTROL.width
        val canvas = DialogCanvas(9, interactive = false, lineWidth = width)
        canvas.label(text, Rect(6, 0, width - 12, 9), DialogFont.LABEL, CardDialog.BUTTON_TEXT)
        return canvas.render()
    }

    fun searchPanel(title: String, hint: String, navigation: DialogNavigation? = null): Component =
        searchPanel(title, hint, navigation, false)

    fun searchPanel(
        title: String,
        hint: String,
        navigation: DialogNavigation?,
        error: Boolean,
        searchIcon: Boolean = true,
    ): Component {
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
            titleBar(title, navigation, width)
            if (searchIcon) compass(0xE092, 12, 45, 12)
            val left = if (searchIcon) 31 else 12
            label(
                hint,
                Rect(left, 45, width - left - 12, 18),
                DialogFont.HINT,
                if (error) TextColor.color(0x821818) else muted,
                centered = false,
            )
        }
        return canvas.render()
    }

    fun render(
        model: GameDialogModel,
        navigation: DialogNavigation? = null,
        backdrop: ((DialogBackdrop?) -> Unit)? = null,
    ): Component = draw(model, false, navigation, backdrop)

    /** Same canvas and artwork as the live view, with inert targets and pending goal strips. */
    fun loading(model: GameDialogModel, navigation: DialogNavigation? = null): Component =
        draw(model, true, navigation)

    private fun draw(
        model: GameDialogModel,
        loading: Boolean,
        navigation: DialogNavigation?,
        backdrop: ((DialogBackdrop?) -> Unit)? = null,
    ): Component {
        require(model.tabs.size <= 3 && model.controls.size <= 3)
        val header = model.detail
        val cold = loading && header == null && model.cards.isEmpty()
        val grid =
            if (cold) GameGrid.layout(6, 2, 0)
            else if (header == null)
                GameGrid.layout(model.cards.size, model.featured, model.pageIndex)
            else GameGrid.detail(model.cards, model.kits, model.pageIndex)
        val queueSlot =
            if (header == null || model.queueChoice == null || loading) null
            else grid.cards.firstOrNull { model.cards[it.index].id == model.queueChoice }
        // While joining or leaving, the compass disables the selected card and supplies
        // progress as the status. Keep errors above cards that still offer Leave.
        val pending =
            queueSlot?.takeIf { model.cards[it.index].action == null && model.status != null }
        val banner = model.status.takeIf { pending == null }
        val pendingGoal = (loading || model.pendingGoals) && header?.id in setOf("bedwars", "duel")
        val overviewPager = header == null && grid.pageCount > 1 && model.pagination != null
        val separatePager = overviewPager && model.clearSearch != null
        val standaloneStatus = header == null && model.search == null && model.cards.isEmpty()
        val tabsTop =
            if (header == null) 36 else 117 + if (header.goal != null || pendingGoal) 18 else 0
        val statusTop =
            if (standaloneStatus) 54
            else tabsTop + if (model.tabs.isNotEmpty() || header == null) 36 else 0
        val statusHeight = if (header != null) 27 else 18
        val offset =
            (if (header == null) 0 else statusTop) +
                when {
                    banner != null -> statusHeight
                    header != null && model.tabs.isEmpty() -> CardGrid.LINE_HEIGHT
                    else -> 0
                }
        val sectionY = GameGrid.sectionTop(model.featured) + offset
        val belowSection = if (separatePager) 27 else 0
        // Keep the panel, page controls and scroll range fixed on a partial final page.
        val contentBottom =
            if (grid.pageCount > 1) grid.bodyHeight - 18 - 27
            else grid.cards.lastOrNull()?.let { it.y + it.height }
        val lastBottom = contentBottom?.plus(offset + belowSection)
        val footer =
            when {
                cold -> grid.bodyHeight - 9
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
                // The pack has 40 strip offsets. A queue footer can add another line.
                val strip = minOf(row, 39)
                val origin = 36 + (row - strip) * 9
                compass(0xE100 + strip, 3, origin, 189)
                compass(0xE100 + strip, 192, origin, 189)
            }
            with(CardDialog) { canvas.frame(height, null) }
            titleBar(model.title, navigation)
            if (cold) {
                for (slot in grid.cards) {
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
            // The overview has a 45px band. Centre the 28px icon between title and cards.
            val tabY = if (header == null && banner == null) tabsTop + 9 else tabsTop
            val tabHeight = if (tabY == tabsTop) 36 else 28
            val iconY = tabY + (tabHeight - 28) / 2
            model.tabs.forEachIndexed { index, tab ->
                val x = (384 - model.tabs.size * 100) / 2 + index * 100 + 6
                art(
                    if (tab.selected) DialogArt.TAB_SQUARE_SELECTED else DialogArt.TAB_SQUARE,
                    x + 3,
                    iconY,
                )
                val icon =
                    when (tab.icon) {
                        DialogIcon.GENERAL -> DialogArt.NAV_SOCIAL
                        DialogIcon.REGION -> DialogArt.NAV_GAMEPLAY
                        else -> DialogArt.GLOBE
                    }
                art(icon, x + 7, iconY + 4)
                label(
                    tab.label,
                    Rect(x + 36, tabY, 60, tabHeight),
                    DialogFont.LABEL,
                    if (tab.selected) ink else muted,
                    tab.selected,
                    false,
                )
                controlHit(
                    Rect(x, tabY, 94, tabHeight),
                    Rect(x + 3, iconY, 28, 28),
                    tab.action.takeUnless { tab.selected },
                )
            }
            banner?.let {
                if (standaloneStatus) {
                    compass(if (loading) 0xE092 else 0xE0B3, 12, statusTop, if (loading) 12 else 15)
                }
                val waiting = model.queueChoice != null && header != null && queueSlot == null
                if (waiting) queueDots(8, statusTop + 9)
                val start = if (standaloneStatus) 36 else if (waiting) 30 else 7
                label(
                    it.replace("…", "..."),
                    Rect(start, statusTop, 377 - start, statusHeight),
                    DialogFont.HINT,
                    muted,
                    centered = false,
                )
            }
            if (header == null) {
                // Use the last free line above the list for the hit area. Keep the card
                // positions fixed and centre the visible row four pixels lower within it.
                val lower = model.cards.size > model.featured && !separatePager
                val top = sectionY
                val shift = if (lower) 4 else 0
                val hitHeight = if (lower) 27 else 18
                if (overviewPager) {
                    val pages = requireNotNull(model.pagination)
                    if (separatePager) with(CardDialog) { canvas.pagination(top + 18, grid, pages) }
                    else {
                        fun arrow(x: Int, symbol: String, control: DialogControl) {
                            val rect = Rect(x, top + shift, 36, 18)
                            label(
                                symbol,
                                rect,
                                DialogFont.LABEL,
                                if (control.action == null) TextColor.color(0x747474) else ink,
                                true,
                            )
                            controlHit(Rect(x, top, 36, hitHeight), rect, control.action)
                        }
                        arrow(148, "<", pages.previous)
                        label(pages.label, Rect(184, top + shift, 74, 18), DialogFont.HINT, muted)
                        arrow(258, ">", pages.next)
                    }
                }
                model.search?.let { control ->
                    val target = Rect(300, top, 78, hitHeight)
                    label(
                        control.label,
                        Rect(target.x + 19, top + shift, target.width - 19, 18),
                        DialogFont.HINT,
                        muted,
                        centered = false,
                    )
                    compass(if (lower) 0xE093 else 0xE092, target.x + 1, top, 12)
                    controlHit(
                        target,
                        Rect(target.x, top + shift, target.width, 18),
                        control.action,
                    )
                }
                model.section?.let {
                    model.clearSearch?.let { clear ->
                        with(CardDialog) {
                            canvas.control(
                                clear,
                                198,
                                top,
                                hitHeight,
                                labelOffset = if (lower) 0 else 1,
                                faceOffset = if (lower) -1 else 0,
                            )
                        }
                    }
                    val end =
                        when {
                            model.clearSearch != null -> 192
                            overviewPager -> 148
                            model.search != null -> 294
                            else -> 378
                        }
                    val inkBox = DialogFont.HINT.fit(it, end - 6, false).ink
                    val band = Rect(6, top, end - 6, 18)
                    val title =
                        if (lower)
                            Rect(
                                6,
                                CardGrid.headingY(top, inkBox.height),
                                band.width,
                                inkBox.height,
                            )
                        else band
                    label(it, title, DialogFont.HINT, muted, centered = false)
                    val start = band.x + inkBox.width + 6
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
            for (bounds in grid.cards.takeUnless { cold }.orEmpty()) {
                val card = model.cards[bounds.index]
                val shift = if (bounds.index >= model.featured) belowSection else 0
                val rect = Rect(bounds.x, bounds.y + offset + shift, bounds.width, bounds.height)
                val leave = bounds == queueSlot && card.action != null
                val button =
                    if (leave)
                        Rect(
                            if (model.kits) rect.x + 31 else rect.right - 103,
                            rect.y + if (model.kits) 18 else 9,
                            if (model.kits) DialogArt.KIT_LEAVE.width else 96,
                            18,
                        )
                    else null
                if (header == null) {
                    picture(card, rect, false)
                    if (
                        (loading || model.pendingGoals) &&
                            bounds.index < model.featured &&
                            card.goal == null
                    )
                        goalSkeleton(rect.x, rect.bottom - 18, rect.width)
                } else
                    choice(
                        card,
                        rect,
                        model.kits,
                        header.id,
                        card.id == model.matchedChoice,
                        button,
                        model.status.takeIf { bounds == pending },
                    )
                val hint =
                    card.hover
                        ?: listOfNotNull(card.detail, card.play)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                fun tooltip(marker: Component?): Component {
                    val builder = Component.text()
                    if (marker != null) builder.append(marker)
                    builder.append(Component.text(card.title, gold))
                    if (hint.isNotBlank())
                        builder
                            .append(Component.newline())
                            .append(Component.text(hint, TextColor.color(0xffffff)))
                    return builder.build()
                }
                when {
                    button != null ->
                        controlHit(
                            button,
                            if (model.kits) button.copy(height = DialogArt.KIT_LEAVE.height)
                            else button,
                            card.action,
                        )
                    header != null && !model.kits && card.play != null -> {
                        val face = Rect(rect.right - 103, rect.y + 9, 96, 18)
                        controlHit(face, face, card.action)
                        // Keep the rest of the choice clickable with its description.
                        val hintText = tooltip(null)
                        hit(rect.copy(height = 9), card.action, hintText)
                        hit(Rect(rect.x, face.y, face.x - rect.x, 18), card.action, hintText)
                        hit(
                            Rect(face.right, face.y, rect.right - face.right, 18),
                            card.action,
                            hintText,
                        )
                        if (rect.bottom > face.bottom)
                            hit(
                                Rect(rect.x, face.bottom, rect.width, rect.bottom - face.bottom),
                                card.action,
                                hintText,
                            )
                    }
                    header != null -> hit(rect, card.action, tooltip(null))
                    else -> {
                        val marker = outline(rect, height, card.title, hint)
                        outlineHits(rect, card.action) { row ->
                            tooltip(marker.content(outlineRows[row]))
                        }
                    }
                }
            }
            with(CardDialog) {
                if (pager > 0) canvas.pagination(footer, grid, requireNotNull(model.pagination))
                model.controls.forEachIndexed { index, control ->
                    canvas.control(
                        control,
                        (384 - model.controls.size * 108) / 2 + 6 + index * 108,
                        footer + pager,
                        // The lower frame consumes three pixels of the bottom margin.
                        rowHeight = 27,
                        faceOffset = -2,
                    )
                }
            }
        }
        backdrop?.invoke(canvas.backdrop())
        return canvas.render()
    }

    /** Cards and footer icons share the outline shader. Keep its markers at the tooltip origin. */
    internal val outlineRows =
        List(117) { row ->
            // Each strip carries two segments for each of the four edges.
            String(CharArray(8) { (0xE010 + row * 8 + it).toChar() })
        }

    internal fun outline(
        rect: Rect,
        height: Int,
        title: String,
        hint: String,
        panelWidth: Int = 383,
    ): net.kyori.adventure.text.TextComponent {
        val favourite = rect.width == 100 && rect.height == 36
        val headerIcon = rect.width == 18 && rect.height == 18
        val footerIcon = rect.width == 28 && rect.height == 28
        if (footerIcon)
            require(rect.y == height - 37 && rect.x in listOf(54, 160, 178, 282, 302, 314, 346))
        val shape =
            when {
                headerIcon || favourite -> rect.x
                footerIcon ->
                    when (rect.x) {
                        54 -> 4
                        178 -> 5
                        302 -> 6
                        160 -> 3
                        314 -> 0
                        346 -> 1
                        else -> 2
                    }
                rect.height == 81 -> if (rect.width == 372) 7 else if (rect.x == 6) 5 else 6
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
        // Headers encode the panel width and local x. The hovered strip supplies the exact y.
        val encodedRow =
            when {
                favourite -> 53
                headerIcon -> if (panelWidth == SEARCH_WIDTH) 61 else 62
                footerIcon -> 63
                else -> rect.y / 9
            }
        val payload =
            (width shl 15) or
                (encodedRow shl 9) or
                (if (headerIcon || favourite) shape else ((height / 9) shl 3) or shape)
        // Eight 2px glyphs. Cancel their advance so the tooltip text stays flush left.
        return Component.text(outlineRows.first())
            .font(net.kyori.adventure.key.Key.key("grounds", "menu/outline"))
            .color(TextColor.color(payload))
            .shadowColor(net.kyori.adventure.text.format.ShadowColor.none())
            .decoration(net.kyori.adventure.text.format.TextDecoration.BOLD, false)
            .append(
                Component.text("\uF804")
                    .font(net.kyori.adventure.key.Key.key("grounds", "menu/space"))
            )
    }

    /** Centre the visible Vanilla icon and bold caption together, excluding texture padding. */
    internal fun badgeLayout(badge: Rect, caption: String, ranked: Boolean): Pair<Int, Rect> {
        // Opaque columns of the helmet are 3..12, those of the star are 2..14.
        val inset = if (ranked) 3 else 2
        val iconWidth = if (ranked) 10 else 13
        val gap = 4
        val maxWidth = 101
        val ink = DialogFont.HINT.fit(caption, maxWidth, true).ink
        val left = badge.centredX(iconWidth + gap + ink.width)
        // Round half pixels down the screen to keep lowercase stems on the icon's centre line.
        val top = badge.y + (badge.height - ink.height + 1) / 2
        return (left - inset) to Rect(left + iconWidth + gap, top, maxWidth, ink.height)
    }

    internal fun DialogCanvas.picture(card: GameCard, rect: Rect, header: Boolean) {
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
                val badge = Rect(rect.x, rect.y + 9, 122, 15)
                val (iconX, text) = badgeLayout(badge, it, purple)
                compass(if (purple) 0xE082 else 0xE081, badge.x, badge.y, badge.width)
                compass(if (purple) 0xE091 else 0xE090, iconX, badge.y, if (purple) 13 else 15)
                label(
                    it,
                    text,
                    DialogFont.HINT,
                    if (purple) TextColor.color(0xffffff) else ink,
                    bold = true,
                    centered = false,
                )
            }
            card.goal?.let { goal(it, rect.x, rect.bottom - 18, rect.width) }
        }
        val left = if (small) 39 else 48
        val bottom = rect.bottom - if (featured) 23 else 5
        val width = rect.width - left - 4
        if (
            (!header && !featured) ||
                !featuredTitle(
                    card.title,
                    rect.x + left,
                    if (header) rect.y + 27 else rect.y + 63,
                    width,
                )
        )
            label(
                card.title,
                Rect(rect.x + left, if (header) rect.y + 27 else bottom - 30, width, 16),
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
                if (header) rect.y + 46 else bottom - 13,
                width,
                if (header) 18 else 13,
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
        leave: Rect?,
        progress: String?,
    ) {
        val kit = card.id.lowercase().substringAfterLast(':')
        val tint =
            if (card.action == null && !matched) TextColor.color(0x989898)
            else net.kyori.adventure.text.format.NamedTextColor.WHITE
        if (kits) {
            val index =
                listOf("vanilla", "uhc", "pot", "netherite", "smp", "sword", "axe", "bow", "mace")
                    .indexOf(kit)
                    .coerceAtLeast(0)
            compass(
                if (rect.width == 183) 0xE209 else 0xE200 + index,
                rect.x,
                rect.y,
                rect.width,
                tint,
            )
        } else {
            val index =
                listOf("duel", "bedwars", "getdown", "keystone", "survivalgames")
                    .indexOf(mode)
                    .coerceAtLeast(0)
            compass(0xE210 + index * 2, rect.x, rect.y, 186, tint)
            compass(0xE211 + index * 2, rect.x + 186, rect.y, 186, tint)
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
                    when (kit) {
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
        val iconX = rect.x + 8
        if (code == 0xE0A3) compass(0xE0AA, iconX, rect.y + 9, 12, TextColor.color(0xe83e63))
        compass(code, iconX, rect.y + 9, widthPx)
        val subtitle =
            when {
                progress != null ->
                    (if (kits) card.play ?: progress else progress).trimEnd('…', '.', ' ')
                kits && leave != null -> ""
                kits -> card.play ?: card.detail
                else -> card.detail
            }
        val showButton = progress == null && (!kits || leave != null) && card.play != null
        val width = rect.width - 35 - if (!kits && showButton) 104 else 0
        // The second line of a queued kit is occupied by Leave. Keep its pulse beside the title.
        val titleInset = if (kits && leave != null) 21 else 0
        val detailInset = if (progress != null || (!kits && leave != null)) 21 else 0
        if (titleInset > 0) queueDots(rect.x + 31, rect.y, Key.key("grounds", "menu/queue_title"))
        if (detailInset > 0)
            queueDots(rect.x + 31, rect.y + 18, Key.key("grounds", "menu/queue_detail"))
        label(
            card.title,
            Rect(
                rect.x + 31 + titleInset,
                rect.y +
                    when {
                        kits && leave != null -> 2
                        subtitle.isBlank() -> 11
                        else -> 5
                    },
                width - titleInset,
                14,
            ),
            DialogFont.LABEL,
            if (matched) gold else TextColor.color(0xffffff),
            true,
            false,
        )
        label(
            subtitle,
            Rect(rect.x + 31 + detailInset, rect.y + 19, width - detailInset, 13),
            DialogFont.HINT,
            TextColor.color(0xffeed9),
            centered = false,
        )
        if (showButton) {
            val face =
                leave?.let { if (kits) it.copy(height = DialogArt.KIT_LEAVE.height) else it }
                    ?: Rect(rect.right - 103, rect.y + 9, 96, 18)
            if (card.action != null)
                art(
                    if (kits) DialogArt.KIT_LEAVE else DialogArt.CONTROL,
                    face.x,
                    face.y,
                    CardDialog.BUTTON_TINT,
                )
            label(
                card.play,
                face.inset(3, 0, 3, 0),
                DialogFont.LABEL,
                if (card.action == null) gold else CardDialog.BUTTON_TEXT,
            )
        }
    }
}
