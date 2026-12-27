package gg.grounds.gui.dialog

import gg.grounds.gui.layout.Rect
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.`object`.PlayerHeadObjectContents

/** Packed Java panels. The host owns the actions and lifecycle. */
object HubDialog {
    private val captions =
        intArrayOf(0xb7ffcc, 0xf7d5ff, 0xffe6ac, 0xd5faff, 0xcfffea, 0xfff2ab, 0xffd7ec, 0xefffc9)

    private fun DialogCanvas.rule(start: Int, end: Int, y: Int) {
        var x = start
        for (bit in 7 downTo 0) {
            val width = 1 shl bit
            while (x + width <= end) {
                hub(35 + bit, x, y, width)
                x += width
            }
        }
    }

    internal fun DialogCanvas.heading(
        text: String,
        y: Int,
        end: Int,
        start: Int = 6,
        aboveCards: Boolean = false,
    ) {
        val width = end - start - 7
        val ink = DialogFont.LABEL.fit(text, width, false).ink
        val rect =
            if (aboveCards) Rect(start, CardGrid.headingY(y, ink.height), width, ink.height)
            else Rect(start, y, width, 18)
        label(text, rect, DialogFont.LABEL, TextColor.color(0x343238), centered = false)
        rule(start + 7 + ink.width, end, y + 9)
    }

    fun render(
        play: String,
        all: DialogControl,
        games: List<GameCard>,
        community: String,
        friends: DialogCard,
        party: DialogCard,
        lobby: DialogCard,
        number: Int,
        profile: DialogControl,
        settings: DialogControl,
        navigation: DialogNavigation? = null,
    ): Component {
        require(games.size <= 2)
        val gamesTop = 36 + CardGrid.HEADING_HEIGHT
        val communityTop = gamesTop + if (games.isEmpty()) 0 else 81 + CardGrid.LINE_HEIGHT
        val socialTop = communityTop + CardGrid.HEADING_HEIGHT
        val lobbyTop = socialTop + CardGrid.ROW_STEP
        val height = lobbyTop + CardGrid.ROW_HEIGHT + 45
        val canvas = DialogCanvas(height)
        with(canvas) {
            for (row in 0 until (height - 45) / 9) {
                compass(0xE100 + row, 3, 36, 189)
                compass(0xE100 + row, 192, 36, 189)
            }
            with(CardDialog) { canvas.frame(height, null) }
            titleBar("Grounds", navigation)
            // Both rules sit two font rows above their cards. Align the ink with the rule.
            heading(play, gamesTop - CardGrid.HEADING_HEIGHT, 294, aboveCards = true)
            val browse = Rect(300, 40, 78, 18)
            hub(34, browse.x, 36, browse.width)
            label(
                all.label,
                Rect(302, browse.y, 61, 18),
                DialogFont.LABEL,
                TextColor.color(0xffefc6),
                shadow = true,
            )
            controlHit(browse, all.action)
            games.forEachIndexed { i, card ->
                val wide = games.size == 1
                val rect =
                    Rect(
                        CardGrid.GUTTER + CardGrid.COLUMN_STEP * i,
                        gamesTop,
                        if (wide) 372 else 183,
                        81,
                    )
                val code = 48 + 3 * GameDialog.modes.indexOf(card.id).coerceAtLeast(0)
                if (wide) {
                    hub(code + 1, rect.x, rect.y, 186)
                    hub(code + 2, rect.x + 186, rect.y, 186)
                } else hub(code, rect.x, rect.y, 183)
                val x = rect.x + 41
                val width = rect.width - 46
                hubTitle(
                    card.title,
                    Rect(x, rect.y + 45, width, 18),
                    TextColor.color(0xffffff),
                    centered = false,
                    shadow = true,
                )
                label(
                    card.badge ?: card.detail,
                    Rect(x, rect.y + 63, width, 15),
                    DialogFont.LABEL,
                    TextColor.color(if (card.id == "duel") 0x99ecff else 0xffdf8d),
                    centered = false,
                    shadow = true,
                )
                val hint = card.hover ?: card.detail
                val marker = GameDialog.outline(rect, height, card.title, hint)
                outlineHits(rect, card.action) { row ->
                    val tooltip =
                        Component.text()
                            .append(marker.content(GameDialog.outlineRows[row]))
                            .append(Component.text(card.title, TextColor.color(0xffdc67)))
                    if (hint.isNotBlank())
                        tooltip
                            .append(Component.newline())
                            .append(Component.text(hint, TextColor.color(0xffffff)))
                    tooltip.build()
                }
            }
            heading(community, communityTop, 378, aboveCards = true)
            val statusFont = detailFont(CardGrid.CARD_WIDTH, friends, party)
            fun social(card: DialogCard, x: Int, partyCard: Boolean) {
                val rect = Rect(x, socialTop, CardGrid.CARD_WIDTH, CardGrid.ROW_HEIGHT)
                landscape(if (partyCard) 1 else 0, rect, false, TextColor.color(0xb0b0b0))
                art(if (partyCard) DialogArt.PARTY else DialogArt.FRIENDS, x + 5, socialTop + 6)
                cardText(card, rect, statusFont, if (partyCard) 0xf1d6ff else 0xaaffda)
            }
            social(friends, CardGrid.GUTTER, false)
            social(party, CardGrid.GUTTER + CardGrid.COLUMN_STEP, true)
            world(
                canvas,
                Rect(CardGrid.GUTTER, lobbyTop, 372, CardGrid.ROW_HEIGHT),
                lobby,
                number - 1,
                DialogArt.CLOCK,
            )
            for ((index, control) in listOf(profile, settings).withIndex()) {
                val x = 314 + 32 * index
                footerButton(control, x, height) { y ->
                    if (index == 0) hub(97, x + 4, y + 1, 20)
                    else art(DialogArt.NAV_GENERAL, x + 4, y + 4)
                }
            }
        }
        return canvas.render()
    }

    private fun textWidth(cardWidth: Int) = cardWidth - CardGrid.TEXT_INSET - 5

    private fun detailFont(cardWidth: Int, vararg cards: DialogCard): DialogFont =
        if (cards.all { GameDialog.fitsLabel(it.detail, textWidth(cardWidth), false, false) })
            DialogFont.LABEL
        else DialogFont.HINT

    private fun DialogCanvas.cardText(card: DialogCard, rect: Rect, status: DialogFont, tint: Int) {
        val top = rect.y + 6
        val x = rect.x + CardGrid.TEXT_INSET
        val width = textWidth(rect.width)
        val selected = TextColor.color(0xffda68)
        label(
            card.title,
            Rect(x, top, if (card.selected) width - 11 else width, 16),
            DialogFont.HEADER,
            if (card.selected) selected else TextColor.color(0xffffff),
            centered = false,
            shadow = true,
            fixedBaseline = true,
        )
        val detailTop = top + 16 + if (status == DialogFont.HINT) 1 else 0
        label(
            card.detail,
            Rect(x, detailTop, width, 10),
            status,
            if (card.selected) selected else TextColor.color(tint),
            centered = false,
            shadow = true,
            fixedBaseline = true,
        )
        if (!card.selected) controlHit(rect, card.action)
    }

    // The pack has fixed hit widths. Overlap the last strip inside the caption so that
    // short labels never make the empty space between adjacent controls clickable.
    private fun DialogCanvas.captionHit(rect: Rect, icon: Rect, control: DialogControl) {
        if (control.action == null) return
        var left = rect.x
        while (left < rect.right) {
            val remaining = rect.right - left
            val width =
                when {
                    remaining >= 108 -> 108
                    remaining >= 78 -> 78
                    remaining >= 36 -> 36
                    else -> 28
                }
            controlHit(
                Rect(minOf(left, rect.right - width), rect.y, width, rect.height),
                icon,
                control.action,
            )
            left += width
        }
    }

    private fun DialogCanvas.actionCaption(
        control: DialogControl,
        iconX: Int,
        height: Int,
        danger: Boolean = false,
    ) {
        val width = DialogFont.LABEL.fit(control.label, 144, false).ink.width.coerceAtLeast(28)
        val rect = Rect(iconX - 6 - width, height - 28, width, 10)
        label(
            control.label,
            rect.copy(width = 144),
            DialogFont.LABEL,
            TextColor.color(if (danger) 0x821818 else 0x343238),
            centered = false,
        )
        captionHit(rect, Rect(iconX, height - 37, 28, 28), control)
    }

    private fun DialogCanvas.footerButton(
        control: DialogControl,
        x: Int,
        height: Int,
        danger: Boolean = false,
        drawIcon: (Int) -> Unit,
    ) {
        val y = height - 37
        art(DialogArt.TAB_SQUARE, x, y, TextColor.color(if (danger) 0xff9898 else 0xffffff))
        drawIcon(y)
        val square = Rect(x, y, 28, 28)
        tooltipControl(square, height, control)
    }

    private fun DialogCanvas.tooltipControl(square: Rect, height: Int, control: DialogControl) {
        val marker = GameDialog.outline(square, height, control.label, "")
        controlHit(square, square, control.action) { row ->
            Component.text()
                .append(marker.content(GameDialog.outlineRows[row]))
                .append(Component.text(control.label))
                .build()
        }
    }

    enum class SocialTab(internal val icon: DialogArt) {
        FRIENDS(DialogArt.FRIENDS),
        REQUESTS(DialogArt.REQUESTS),
        SENT(DialogArt.SENT),
        PARTY(DialogArt.PARTY),
        INVITES(DialogArt.ALERTS),
    }

    // Vanilla 26.4.1 can reuse a closed skin texture after a resource reload on Vulkan.
    private fun avatarVariant(head: PlayerHeadObjectContents) =
        Math.floorMod(head.id()?.hashCode() ?: head.name().hashCode(), 8)

    fun people(
        title: String,
        cards: List<DialogCard>,
        palette: List<Int>,
        empty: String,
        heading: String,
        controls: List<DialogControl>,
        heads: List<PlayerHeadObjectContents?> = emptyList(),
        tabs: Map<SocialTab, DialogControl> = emptyMap(),
        pager: DialogPagination? = null,
        danger: Set<String> = emptySet(),
        navigation: DialogNavigation? = null,
        packAvatars: Boolean = false,
        feedback: String? = null,
        feedbackError: Boolean = false,
        modal: Boolean = false,
        backdrop: ((DialogBackdrop?) -> Unit)? = null,
    ): Component {
        require(cards.size <= 6 && cards.size == palette.size && controls.size <= 8)
        require(tabs.size <= 3)
        val tabsTop = 45
        val noticeTop = if (tabs.isEmpty()) tabsTop else tabsTop + 54
        val top = noticeTop + if (feedback == null) 0 else 18
        val headingHeight = if (heading.isEmpty()) 0 else 18
        val rows = if (pager != null) 3 else maxOf(1, (cards.size + 1) / 2)
        val actions = top + rows * CardGrid.ROW_STEP + if (pager != null) 27 else 0
        val compact = tabs.isNotEmpty() && controls.size in 1..2
        val height =
            actions +
                9 +
                when {
                    controls.isEmpty() -> 0
                    compact -> 36
                    else -> headingHeight + ((controls.size + 1) / 2) * 27
                }
        val canvas = DialogCanvas(height, leadingRows = if (modal) 5 else 0)
        with(canvas) {
            for (row in 0 until (height - 45) / 9) {
                compass(0xE100 + row, 3, 36, 189)
                compass(0xE100 + row, 192, 36, 189)
            }
            with(CardDialog) { canvas.frame(height, null) }
            val ink = TextColor.color(0x343238)
            titleBar(title, navigation)
            tabs.entries.forEachIndexed { index, (tab, control) ->
                val x = 192 - 60 * (tabs.size - 1) + index * 120
                val current = control.action == null
                art(
                    if (current) DialogArt.TAB_SQUARE_SELECTED else DialogArt.TAB_SQUARE,
                    x - 14,
                    tabsTop,
                )
                art(tab.icon, x - 12, tabsTop + 2)
                label(
                    control.label,
                    Rect(x - 54, tabsTop + 29, 108, 16),
                    DialogFont.LABEL,
                    ink,
                    bold = current,
                )
                val icon = Rect(x - 14, tabsTop, 28, 28)
                controlHit(icon, control.action)
                // Keep the outline on the icon even when pointing at its caption.
                val width = DialogFont.LABEL.fit(control.label, 108, current).ink.width
                val hitWidth = width.coerceAtLeast(28)
                captionHit(Rect(x - hitWidth / 2, tabsTop + 29, hitWidth, 16), icon, control)
            }
            if (feedback != null)
                label(
                    feedback,
                    Rect(6, noticeTop, 372, 18),
                    DialogFont.HINT,
                    TextColor.color(if (feedbackError) 0x821818 else 0x145128),
                )
            if (cards.isEmpty()) label(empty, Rect(9, top, 365, 36), DialogFont.HINT, ink)
            cards.forEachIndexed { i, card ->
                world(
                    canvas,
                    Rect(
                        CardGrid.GUTTER + CardGrid.COLUMN_STEP * (i % 2),
                        top + CardGrid.ROW_STEP * (i / 2),
                        CardGrid.CARD_WIDTH,
                        CardGrid.ROW_HEIGHT,
                    ),
                    card,
                    palette[i],
                    DialogArt.NAV_SOCIAL,
                    heads.getOrNull(i),
                    packAvatars,
                )
            }
            pager?.let {
                val y = actions - 27
                for ((x, b) in
                    listOf(CardGrid.PREVIOUS_X to it.previous, CardGrid.NEXT_X to it.next)) {
                    if (b.action != null) art(DialogArt.CONTROL, x, y)
                    label(
                        b.label,
                        Rect(x, y, 96, 18),
                        DialogFont.LABEL,
                        if (b.action == null) ink else TextColor.color(0xffffff),
                        shadow = b.action != null,
                    )
                    controlHit(Rect(x, y, 96, 18), b.action)
                }
                label(it.label, Rect(104, y, 176, 18), DialogFont.LABEL, ink)
            }
            if (compact) {
                rule(6, 378, actions)
                controls.forEachIndexed { index, control ->
                    val x = if (index == controls.lastIndex) 346 else 160
                    val destructive = control.label in danger
                    actionCaption(control, x, height, destructive)
                    footerButton(control, x, height, destructive) { y ->
                        if (destructive) hub(if (controls.size == 2) 98 else 99, x + 4, y + 1, 20)
                        else art(DialogArt.REQUESTS, x + 2, y + 2)
                    }
                }
            } else if (controls.isNotEmpty()) {
                if (heading.isNotEmpty()) heading(heading, actions, 378)
                buttons(controls, actions + headingHeight, danger)
            }
        }
        backdrop?.invoke(canvas.backdrop())
        return canvas.render()
    }

    private fun DialogCanvas.buttons(controls: List<DialogControl>, top: Int, danger: Set<String>) {
        controls
            .sortedBy { it.label in danger }
            .forEachIndexed { i, b ->
                val x = if (i == controls.lastIndex && i % 2 == 0) 100 else 6 + i % 2 * 189
                val y = top + i / 2 * 27
                hub(if (b.label in danger) 80 else 79, x, y, 183)
                label(b.label, Rect(x + 4, y, 175, 18), DialogFont.LABEL, shadow = true)
                controlHit(Rect(x, y, 183, 18), b.action)
            }
    }

    enum class ProfileIcon {
        MESSAGE,
        INVITE,
        REMOVE,
        PROMOTE,
        KICK,
    }

    fun profile(
        title: String,
        head: PlayerHeadObjectContents,
        status: String,
        bio: String,
        gamesLabel: String,
        games: List<GameCard>,
        timeLabel: String,
        stats: List<Pair<String, String>>,
        heading: String,
        controls: List<DialogControl>,
        danger: Set<String>,
        pageTitle: String = title,
        navigation: DialogNavigation? = null,
        icons: Map<String, ProfileIcon> = emptyMap(),
        packAvatars: Boolean = false,
        feedback: String? = null,
        backdrop: ((DialogBackdrop?) -> Unit)? = null,
    ): Component {
        val rows = if (games.isEmpty() && stats.isEmpty()) 0 else if (games.size > 2) 2 else 1
        val cardsTop = 144 + CardGrid.HEADING_HEIGHT
        val noticeTop = if (rows == 0) 144 else cardsTop + rows * CardGrid.ROW_STEP
        val actions = noticeTop + if (feedback == null) 0 else 18
        val compact = controls.size in 1..3 && controls.all { it.label in icons }
        val footer =
            actions +
                when {
                    controls.isEmpty() -> 0
                    compact -> 36
                    else -> 18 + ((controls.size + 1) / 2) * 27
                }
        val height = footer + 9
        val canvas = DialogCanvas(height)
        with(canvas) {
            for (row in 0 until (height - 45) / 9) {
                compass(0xE100 + row, 3, 36, 189)
                compass(0xE100 + row, 192, 36, 189)
            }
            with(CardDialog) { canvas.frame(height, null) }
            titleBar(pageTitle, navigation)
            hub(69, 6, 45, 186)
            hub(70, 192, 45, 186)
            if (packAvatars) hub(120 + avatarVariant(head), 22, 63, 56)
            else head(head, 50, 45, false, true)
            hubTitle(
                title,
                Rect(91, 56, 280, 28),
                TextColor.color(0xffffff),
                centered = false,
                shadow = true,
            )
            label(
                status,
                Rect(91, 86, 280, 18),
                DialogFont.LABEL,
                TextColor.color(0xbde9ec),
                centered = false,
                shadow = true,
            )
            label(bio, Rect(91, 104, 280, 18), DialogFont.LABEL, centered = false, shadow = true)
            if (games.isNotEmpty()) heading(gamesLabel, 144, 212, aboveCards = true)
            games.take(3).forEachIndexed { i, game ->
                val x = CardGrid.GUTTER + i % 2 * (100 + CardGrid.GUTTER)
                val y = cardsTop + i / 2 * CardGrid.ROW_STEP
                hub(71 + GameDialog.modes.indexOf(game.id).coerceAtLeast(0), x, y, 100)
                val icon = game.id in setOf("bedwars", "duel", "getdown", "survivalgames")
                val available = if (icon) 66 else 94
                label(
                    game.title,
                    Rect(x + if (icon) 31 else 3, y, available, 36),
                    DialogFont.LABEL,
                    shadow = true,
                )
                val tile = Rect(x, y, 100, 36)
                if (GameDialog.fitsLabel(game.title, available, false, false))
                    controlHit(tile, game.action)
                else tooltipControl(tile, height, DialogControl(game.title, game.action))
            }
            if (stats.isNotEmpty()) {
                heading(timeLabel, 144, 378, 220, aboveCards = true)
                hub(78, 220, cardsTop, 158)
                stats.take(2).forEachIndexed { i, (k, v) ->
                    val ink = TextColor.color(0x24212a)
                    label(
                        k,
                        Rect(226, cardsTop + i * 17, 73, 18),
                        DialogFont.LABEL,
                        ink,
                        centered = false,
                    )
                    label(v, Rect(299, cardsTop + i * 17, 76, 18), DialogFont.LABEL, ink)
                }
            }
            if (feedback != null)
                label(
                    feedback,
                    Rect(6, noticeTop, 372, 18),
                    DialogFont.HINT,
                    TextColor.color(0x343238),
                )
            if (compact) {
                rule(6, 378, actions)
                controls.forEachIndexed { index, control ->
                    // One slot per column leaves room for vanilla tooltips on either side.
                    val x =
                        when (controls.size) {
                            1 -> 302
                            2 -> if (index == 0) 54 else 302
                            else -> 54 + 124 * index
                        }
                    footerButton(control, x, height, control.label in danger) { y ->
                        when (icons.getValue(control.label)) {
                            ProfileIcon.MESSAGE -> hub(100, x + 4, y + 1, 20)
                            ProfileIcon.INVITE -> art(DialogArt.PARTY, x + 2, y + 2)
                            ProfileIcon.KICK -> hub(103, x + 4, y + 1, 20)
                            ProfileIcon.REMOVE -> hub(101, x + 4, y + 1, 20)
                            ProfileIcon.PROMOTE -> hub(102, x + 4, y + 1, 20)
                        }
                    }
                }
            } else if (controls.isNotEmpty()) {
                heading(heading, actions, 378)
                buttons(controls, actions + 18, danger)
            }
        }
        backdrop?.invoke(canvas.backdrop())
        return canvas.render()
    }

    internal fun world(
        canvas: DialogCanvas,
        rect: Rect,
        card: DialogCard,
        index: Int,
        icon: DialogArt,
        portrait: PlayerHeadObjectContents? = null,
        packAvatars: Boolean = false,
    ) {
        with(canvas) {
            landscape(index, rect, card.selected)
            if (portrait == null) art(icon, rect.x + 7, rect.y + 8)
            else if (packAvatars) hub(112 + avatarVariant(portrait), rect.x + 7, rect.y + 9, 20)
            else head(portrait, rect.x + 17, rect.y, false)
            cardText(
                card,
                rect,
                detailFont(rect.width, card),
                captions[Math.floorMod(index, captions.size)],
            )
        }
    }
}
