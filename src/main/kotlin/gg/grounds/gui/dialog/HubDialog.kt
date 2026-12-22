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

    internal fun DialogCanvas.heading(text: String, y: Int, end: Int, start: Int = 6) {
        val rect = Rect(start, y, end - start - 7, 18)
        label(text, rect, DialogFont.LABEL, TextColor.color(0x343238), centered = false)
        rule(start + 7 + DialogFont.LABEL.fit(text, rect.width, false).ink.width, end, y + 9)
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
        profileHead: PlayerHeadObjectContents? = null,
    ): Component {
        require(games.size <= 2)
        val section = if (games.isEmpty()) 36 else 117
        val height = section + 162
        val canvas = DialogCanvas(height)
        with(canvas) {
            for (row in 0 until (height - 45) / 9) {
                compass(0xE100 + row, 3, 36, 189)
                compass(0xE100 + row, 192, 36, 189)
            }
            with(CardDialog) { canvas.frame(height, null, flat = true) }
            heading(play, 9, 294)
            val browse = Rect(300, 9, 78, 18)
            hub(34, browse.x, browse.y, browse.width)
            label(
                all.label,
                Rect(302, 9, 61, 18),
                DialogFont.LABEL,
                TextColor.color(0xffefc6),
                shadow = true,
            )
            controlHit(browse, all.action)
            games.forEachIndexed { i, card ->
                val wide = games.size == 1
                val rect = Rect(6 + 189 * i, 36, if (wide) 372 else 183, 81)
                val code = 48 + 3 * GameDialog.modes.indexOf(card.id).coerceAtLeast(0)
                if (wide) {
                    hub(code + 1, rect.x, 36, 186)
                    hub(code + 2, rect.x + 186, 36, 186)
                } else hub(code, rect.x, 36, 183)
                val x = rect.x + 41
                val width = rect.width - 46
                hubTitle(
                    card.title,
                    Rect(x, 81, width, 18),
                    TextColor.color(0xffffff),
                    centered = false,
                    shadow = true,
                )
                label(
                    card.badge ?: card.detail,
                    Rect(x, 99, width, 15),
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
            heading(community, section, 378)
            fun social(card: DialogCard, x: Int, partyCard: Boolean) {
                val y = section + 18
                hub(if (partyCard) 44 else 43, x, y, 183)
                art(if (partyCard) DialogArt.PARTY else DialogArt.FRIENDS, x + 9, y + 10)
                label(
                    card.title,
                    Rect(x + 40, y + 5, 139, 17),
                    DialogFont.HEADER,
                    centered = false,
                    shadow = true,
                )
                label(
                    card.detail,
                    Rect(x + 40, y + 22, 139, 17),
                    if (DialogFont.LABEL.fit(card.detail, 384, false).ink.width <= 139)
                        DialogFont.LABEL
                    else DialogFont.HINT,
                    TextColor.color(if (partyCard) 0xf1d6ff else 0xaaffda),
                    centered = false,
                    shadow = true,
                )
                controlHit(Rect(x, y, 183, 45), card.action)
            }
            social(friends, 6, false)
            social(party, 195, true)
            world(canvas, Rect(6, section + 72, 372, 36), lobby, number - 1, DialogArt.CLOCK)
            rule(6, 378, section + 117)
            val y = section + 126
            for ((control, x, icon) in
                listOf(
                    Triple(profile, 314, DialogArt.NAV_SOCIAL),
                    Triple(settings, 346, DialogArt.NAV_GENERAL),
                )) {
                art(DialogArt.TAB_SQUARE, x, y)
                if (control === profile && profileHead != null) head(profileHead, x + 14, y, true)
                else art(icon, x + 4, y + 4)
                val square = Rect(x, y, 28, 27)
                controlHit(square, square, control.action, control.label)
            }
        }
        return canvas.render()
    }

    enum class SocialTab(internal val icon: DialogArt) {
        FRIENDS(DialogArt.FRIENDS),
        REQUESTS(DialogArt.REQUESTS),
        SENT(DialogArt.SENT),
        PARTY(DialogArt.PARTY),
        INVITES(DialogArt.ALERTS),
    }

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
    ): Component {
        require(cards.size <= 6 && cards.size == palette.size && controls.size <= 8)
        require(tabs.size <= 3)
        val top = if (tabs.isEmpty()) 36 else 99
        val actions = top + maxOf(1, (cards.size + 1) / 2) * 45 + if (pager != null) 27 else 0
        val footer = actions + (if (controls.isEmpty()) 0 else 27 + ((controls.size + 1) / 2) * 27)
        val height = footer + 9
        val canvas = DialogCanvas(height)
        with(canvas) {
            for (row in 0 until (height - 45) / 9) {
                compass(0xE100 + row, 3, 36, 189)
                compass(0xE100 + row, 192, 36, 189)
            }
            with(CardDialog) { canvas.frame(height, null, flat = true) }
            val ink = TextColor.color(0x343238)
            hubTitle(title, Rect(7, 5, 370, 26), ink)
            tabs.entries.forEachIndexed { index, (tab, control) ->
                val x = 192 - 60 * (tabs.size - 1) + index * 120
                val current = control.action == null
                art(
                    if (current) DialogArt.TAB_SQUARE_SELECTED else DialogArt.TAB_SQUARE,
                    x - 14,
                    36,
                )
                art(tab.icon, x - 12, 38)
                label(
                    control.label,
                    Rect(x - 58, 68, 116, 18),
                    DialogFont.LABEL,
                    ink,
                    bold = current,
                )
                controlHit(Rect(x - 14, 36, 28, 27), control.action)
            }
            if (cards.isEmpty()) label(empty, Rect(9, top, 365, 36), DialogFont.HINT, ink)
            cards.forEachIndexed { i, card ->
                world(
                    canvas,
                    Rect(6 + 189 * (i % 2), top + 45 * (i / 2), 183, 36),
                    card,
                    palette[i],
                    DialogArt.NAV_SOCIAL,
                    heads.getOrNull(i),
                )
            }
            pager?.let {
                val y = actions - 27
                for ((x, b) in listOf(6 to it.previous, 276 to it.next)) {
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
                label(it.label, Rect(104, y, 170, 18), DialogFont.LABEL, ink)
            }
            if (controls.isNotEmpty()) {
                heading(heading, actions, 378)
                buttons(controls, actions + 27, danger)
            }
        }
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
    ): Component {
        val rows = if (games.isEmpty() && stats.isEmpty()) 0 else if (games.size > 2) 2 else 1
        val actions = 108 + if (rows == 0) 0 else 18 + rows * 45
        val footer = actions + if (controls.isEmpty()) 0 else 27 + ((controls.size + 1) / 2) * 27
        val height = footer + 9
        val canvas = DialogCanvas(height)
        with(canvas) {
            for (row in 0 until (height - 108) / 9) {
                compass(0xE100 + row, 3, 99, 189)
                compass(0xE100 + row, 192, 99, 189)
            }
            with(CardDialog) { canvas.frame(height, null, flat = true) }
            for (x in listOf(3, 378)) tile(Rect(x, 36, 3, 63), DialogArt.FILL, DialogArt.FILL_EDGE)
            hub(69, 6, 9, 186)
            hub(70, 192, 9, 186)
            head(head, 50, 9, false, true)
            hubTitle(
                title,
                Rect(91, 20, 280, 28),
                TextColor.color(0xffffff),
                centered = false,
                shadow = true,
            )
            label(
                status,
                Rect(91, 50, 280, 18),
                DialogFont.LABEL,
                TextColor.color(0xbde9ec),
                centered = false,
                shadow = true,
            )
            label(bio, Rect(91, 68, 280, 18), DialogFont.LABEL, centered = false, shadow = true)
            if (games.isNotEmpty()) heading(gamesLabel, 108, 211)
            games.take(3).forEachIndexed { i, game ->
                val x = 6 + i % 2 * 105
                val y = 126 + i / 2 * 45
                hub(71 + GameDialog.modes.indexOf(game.id).coerceAtLeast(0), x, y, 100)
                val icon = game.id in setOf("bedwars", "duel", "getdown", "survivalgames")
                label(
                    game.title,
                    Rect(x + if (icon) 31 else 3, y, if (icon) 66 else 94, 36),
                    DialogFont.LABEL,
                    shadow = true,
                )
                controlHit(Rect(x, y, 100, 36), game.action)
            }
            if (stats.isNotEmpty()) {
                heading(timeLabel, 108, 378, 220)
                hub(78, 220, 126, 158)
                stats.take(2).forEachIndexed { i, (k, v) ->
                    val ink = TextColor.color(0x24212a)
                    label(
                        k,
                        Rect(226, 126 + i * 17, 73, 18),
                        DialogFont.LABEL,
                        ink,
                        centered = false,
                    )
                    label(v, Rect(299, 126 + i * 17, 76, 18), DialogFont.LABEL, ink)
                }
            }
            if (controls.isNotEmpty()) {
                heading(heading, actions, 378)
                buttons(controls, actions + 27, danger)
            }
        }
        return canvas.render()
    }

    internal fun world(
        canvas: DialogCanvas,
        rect: Rect,
        card: DialogCard,
        index: Int,
        icon: DialogArt,
        portrait: PlayerHeadObjectContents? = null,
    ) {
        with(canvas) {
            landscape(index, rect, card.selected)
            if (portrait == null) art(icon, rect.x + 7, rect.y + 8)
            else head(portrait, rect.x + 17, rect.y, false)
            val color = TextColor.color(if (card.selected) 0xffda68 else 0xffffff)
            label(
                card.title,
                Rect(rect.x + 39, rect.y + 3, rect.width - 55, 16),
                DialogFont.HEADER,
                color,
                shadow = true,
                centered = false,
            )
            label(
                card.detail,
                Rect(rect.x + 39, rect.y + 19, rect.width - 44, 14),
                DialogFont.LABEL,
                if (card.selected) color
                else TextColor.color(captions[Math.floorMod(index, captions.size)]),
                shadow = true,
                centered = false,
            )
            if (!card.selected) controlHit(rect, card.action)
        }
    }
}
