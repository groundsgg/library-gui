package gg.grounds.gui.dialog

import gg.grounds.gui.layout.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import net.kyori.adventure.text.event.ClickEvent

class GameGridTest {
    @Test
    fun `footer faces are centered with all lines clickable`() {
        val kit = GameCard("bow", "Bow", "Ungewertet")
        val back = ClickEvent.runCommand("/back")
        val npc = ClickEvent.runCommand("/npc")
        val model =
            GameDialogModel(
                "Duels",
                emptyList(),
                List(9) { kit },
                detail = kit,
                kits = true,
                controls = listOf(DialogControl("Zurück", back), DialogControl("Zum NPC", npc)),
            )
        val children = GameDialog.render(model).children()
        assertEquals(
            2,
            children.count {
                (it as? net.kyori.adventure.text.TextComponent)?.content() == "\uF2B3"
            },
        )
        for (action in listOf(back, npc)) {
            var line = 0
            val hits = mutableSetOf<Int>()
            for (child in children) {
                if (child == net.kyori.adventure.text.Component.newline()) line++
                if (child.clickEvent() == action) hits.add(line + 1)
            }
            assertEquals(3, hits.size)
        }
    }

    @Test
    fun `badge centres the icon and visible caption across locales`() {
        val badge = Rect(6, 90, 122, 15)
        for (caption in
            listOf(
                "Empfohlen",
                "Spiel des Tages",
                "Ranked im Fokus",
                "Game of the day",
                "Recommended",
                "Ranked spotlight",
                "Jeu du jour",
                "En vedette",
                "Focus Ranked",
                "Juego del día",
                "Recomendado",
                "Foco Ranked",
            )) {
            val ranked = caption.contains("Ranked")
            val (iconX, text) = GameDialog.badgeLayout(badge, caption, ranked)
            val ink = DialogFont.HINT.fit(caption, text.width, true).ink
            val start = iconX + if (ranked) 3 else 2
            val end = start + if (ranked) 10 else 13
            assertEquals(4, text.x - end, caption)
            val left = start - badge.x
            val right = badge.right - text.x - ink.width
            assertTrue(left >= 2 && right - left in 0..1, caption)
            assertTrue((text.y - badge.y) - (badge.bottom - text.bottom) in 0..1, caption)
            if (caption == "Empfohlen" || caption == "Spiel des Tages") assertEquals(94, text.y)
        }
    }

    @Test
    fun `native height measurement never wraps the right edge of the search panel`() {
        val body = GameDialog.searchPanel("Spiel suchen", "Spiel, Variante oder Kit")
        var cursor = 0
        var peak = 0
        val widths = mutableListOf<Int>()
        fun endLine() {
            assertTrue(
                peak <= cursor,
                "The client would wrap a glyph at $peak when measuring at $cursor",
            )
            widths += cursor
            cursor = 0
            peak = 0
        }
        for (part in body.children()) {
            if (part == net.kyori.adventure.text.Component.newline()) {
                endLine()
                continue
            }
            val text = (part as net.kyori.adventure.text.TextComponent).content()
            val font = requireNotNull(part.font()).value()
            cursor +=
                when (font) {
                    "menu/space" ->
                        text.sumOf { c ->
                            if (c.code < 0xF820) -(1 shl (c.code - 0xF800))
                            else 1 shl (c.code - 0xF820)
                        }
                    "menu/art" ->
                        DialogArt.entries
                            .first {
                                (it.component(
                                        0,
                                        net.kyori.adventure.text.format.NamedTextColor.WHITE,
                                    ) as net.kyori.adventure.text.TextComponent)
                                    .content() == text
                            }
                            .width + 1
                    "menu/compass" ->
                        when (text.single().code) {
                            0xE092 -> 13
                            in 0xE100..0xE109 -> 190
                            in 0xE130..0xE137,
                            in 0xE140..0xE147 -> 4
                            else -> error("Unmeasured search glyph")
                        }
                    else -> {
                        val role =
                            if (font.startsWith("menu/concept_header_")) DialogFont.HEADER
                            else DialogFont.HINT
                        role.fit(text, GameDialog.SEARCH_WIDTH, false).runs.sumOf { it.advance }
                    }
                }
            peak = maxOf(peak, cursor)
        }
        endLine()
        assertEquals(List(6) { GameDialog.SEARCH_WIDTH + 2 }, widths)
    }

    @Test
    fun `search panel uses the compass lens and leaves input to the native dialog`() {
        val body = GameDialog.searchPanel("Spiel suchen", "Spiel, Variante oder Kit")
        assertEquals(
            5,
            body.children().count { it == net.kyori.adventure.text.Component.newline() },
        )
        val glyphs =
            body.children().filterIsInstance<net.kyori.adventure.text.TextComponent>().map {
                it.content()
            }
        for (code in (0xE130..0xE137) + (0xE140..0xE147) + (0xE100..0xE109)) assertTrue(
            code.toChar().toString() in glyphs
        )
        assertTrue(body.children().none { it.clickEvent() != null })
        assertTrue(
            body.children().any {
                (it as? net.kyori.adventure.text.TextComponent)?.content() == "\uE092" &&
                    it.font().toString() == "grounds:menu/compass"
            }
        )
    }

    @Test
    fun `search footer uses the unclipped title and settings button spacing`() {
        fun glyphs(component: net.kyori.adventure.text.Component) =
            component
                .children()
                .filterIsInstance<net.kyori.adventure.text.TextComponent>()
                .filter { it.font()?.value() == "menu/compass" }
                .map { it.content().single().code }
        val header = glyphs(GameDialog.searchTitle("Spiel suchen"))
        assertEquals(GameDialog.SEARCH_WIDTH, 18 + 9 * header.count { it == 0xE153 })
        assertTrue(header.containsAll(listOf(0xE150, 0xE151, 0xE152, 0xE154, 0xE157)))
        assertEquals(12, GameDialog.SEARCH_BUTTON_WIDTH + 2 - DialogArt.CONTROL.width)
        for (text in listOf("Zurück", "Suchen")) {
            val label = GameDialog.searchButton(text)
            assertTrue(glyphs(label).none { it == 0xE155 || it == 0xE156 })
            assertTrue(label.children().none { it.clickEvent() != null })
        }
    }

    @Test
    fun `empty results keep a separate clear button next to search`() {
        val clear = DialogControl("Suche löschen", ClickEvent.runCommand("/reset"))
        val search = DialogControl("Suchen", ClickEvent.runCommand("/search"))
        val view =
            GameDialogModel(
                "Games",
                emptyList(),
                emptyList(),
                section = "Keine Spiele gefunden",
                search = search,
                clearSearch = clear,
            )
        val body = GameDialog.render(view)
        val searchLabel =
            body.children().filterIsInstance<net.kyori.adventure.text.TextComponent>().single {
                it.content() == "Suchen"
            }
        assertEquals(
            net.kyori.adventure.text.format.TextDecoration.State.FALSE,
            searchLabel.decoration(net.kyori.adventure.text.format.TextDecoration.BOLD),
        )
        for (control in listOf(clear, search)) {
            var line = 0
            val hits = mutableSetOf<Int>()
            for (child in body.children()) {
                if (child == net.kyori.adventure.text.Component.newline()) line++
                if (child.clickEvent() == control.action) hits.add(line + 1)
            }
            assertEquals(setOf(9, 10), hits)
        }
        assertTrue(
            GameDialog.render(view.copy(clearSearch = null)).children().none {
                it.clickEvent() == clear.action
            }
        )
    }

    @Test
    fun `section reserves the same space between both card groups`() {
        for (featured in 0..2) for (page in 0..1) {
            val grid = GameGrid.layout(10, featured, page)
            val top = GameGrid.sectionTop(featured)
            if (featured > 0) {
                val card = grid.cards.first()
                assertEquals(9, top - card.y - card.height)
            }
            assertEquals(9, grid.cards[featured].y - top - 18)
        }
        val cold = GameDialogModel("Games", emptyList(), emptyList(), status = "Loading")
        val full =
            cold.copy(
                cards = List(6) { GameCard("fallback", "Game") },
                featured = 2,
                status = null,
                section = "More",
                search = DialogControl("Search", null),
            )
        fun lines(c: net.kyori.adventure.text.Component) =
            c.children().count { it == net.kyori.adventure.text.Component.newline() }
        assertEquals(lines(GameDialog.render(full)), lines(GameDialog.loading(cold)))
    }

    @Test
    fun `featured section moves text and search together without moving the next card`() {
        val search = ClickEvent.runCommand("/search")
        val play = ClickEvent.runCommand("/play")
        for (featured in 0..2) for (page in 0..1) {
            val top = if (featured == 0) 81 else 207
            val listTop = top + 27
            val model =
                GameDialogModel(
                    "Games",
                    emptyList(),
                    List(10) { GameCard("duel", "Duels", action = play) },
                    featured,
                    page,
                    section = "More",
                    search = DialogControl("Search", search),
                )
            val lines = mutableSetOf<Int>()
            var y = 0
            for (child in GameDialog.render(model).children()) {
                if (child == net.kyori.adventure.text.Component.newline()) y += 9
                if (child.clickEvent() == search) lines.add(y + 9)
                if (child.clickEvent() == play) {
                    val pixel =
                        y +
                            9 +
                            ((child as net.kyori.adventure.text.TextComponent)
                                .content()
                                .first()
                                .code and 15)
                    assertTrue(pixel < top - 9 || pixel >= listTop)
                }
                if ((child as? net.kyori.adventure.text.TextComponent)?.content() == "\uE093")
                    assertEquals(top, y)
            }
            assertEquals(setOf(top, top + 9, top + 18), lines)
            assertEquals(listTop, GameGrid.layout(10, featured, page).cards[featured].y)
        }
    }

    @Test
    fun `ten modes keep two highlights and four other games per page`() {
        assertEquals(listOf(0, 1, 2, 3, 4, 5), GameGrid.layout(10, 2, 0).cards.map { it.index })
        assertEquals(listOf(0, 1, 6, 7, 8, 9), GameGrid.layout(10, 2, 1).cards.map { it.index })
        val search = DialogControl("Search", ClickEvent.runCommand("/find"))
        val pager = DialogPagination("1/1", DialogControl("<", null), DialogControl(">", null))
        fun height(n: Int): Int {
            val body =
                GameDialog.render(
                    GameDialogModel(
                        "Games",
                        emptyList(),
                        List(n) { GameCard("fallback", "Test") },
                        minOf(n, 2),
                        pagination = pager,
                        section = "More",
                        search = search,
                    )
                )
            assertEquals(
                1,
                body.children().count {
                    (it as? net.kyori.adventure.text.TextComponent)?.content() ==
                        if (n > 2) "\uE093" else "\uE092"
                },
            )
            assertTrue(body.children().any { it.clickEvent() == search.action })
            return body.children().count { it == net.kyori.adventure.text.Component.newline() }
        }
        assertTrue(height(0) < height(3))
        assertTrue(height(3) < height(10))
        assertEquals(372, GameGrid.layout(1, 0, 0).cards.single().width)
        assertEquals(372, GameGrid.layout(1, 1, 0).cards.single().width)
    }

    @Test
    fun `queued overview uses registered background strips and one distinct leave action`() {
        val leave = ClickEvent.runCommand("/leave")
        val model =
            GameDialogModel(
                "Games",
                emptyList(),
                List(10) { GameCard("duel", "Duels") },
                featured = 2,
                status = "Waiting",
                section = "More",
                search = DialogControl("Search", null),
                controls = listOf(DialogControl("Leave", leave)),
            )
        val body = GameDialog.render(model)
        assertTrue(body.children().any { it.clickEvent() == leave })
        assertTrue(
            body.children().none {
                (it as? net.kyori.adventure.text.TextComponent)?.content() == "\uE128"
            }
        )
        val kits =
            listOf("vanilla", "uhc", "pot", "netherite", "smp", "sword", "axe", "bow", "mace").map {
                GameCard(it, it)
            }
        val detail =
            GameDialog.render(
                model.copy(
                    cards = kits,
                    featured = 0,
                    kits = true,
                    detail = GameCard("duel", "Duels"),
                    matchedChoice = "bow",
                )
            )
        for (code in 0xE200..0xE208) assertEquals(
            1,
            detail.children().count {
                (it as? net.kyori.adventure.text.TextComponent)?.content() ==
                    code.toChar().toString()
            },
        )
        assertTrue(detail.children().all { it.clickEvent() == null || it.clickEvent() == leave })
    }

    @Test
    fun `availability stays on the subtitle row without a second progress label or a layout jump`() {
        for (kits in listOf(false, true)) {
            val card = GameCard("solo", "Solo", "24 Plätze", play = "Prüfen…")
            val view =
                GameDialogModel(
                    "Game",
                    emptyList(),
                    listOf(card),
                    detail = GameCard("survivalgames", "SurvivalGames"),
                    kits = kits,
                    status = "Verfügbarkeit wird geprüft …",
                    queueChoice = card.id,
                )
            fun parts(model: GameDialogModel) =
                GameDialog.render(model)
                    .children()
                    .filterIsInstance<net.kyori.adventure.text.TextComponent>()
            val pending = parts(view)
            val ready = parts(view.copy(status = null, queueChoice = null))
            assertEquals(
                ready.count { it.content() == "\n" },
                pending.count { it.content() == "\n" },
            )
            val line = pending.takeWhile { it.content() != "\uE008" }.count { it.content() == "\n" }
            assertEquals(16, line)
            val text = pending.joinToString("") { it.content() }
            assertTrue(
                text.lines()[line].contains(if (kits) "Prüfen" else "Verfügbarkeit wird geprüft")
            )
            assertTrue(pending.none { it.clickEvent() != null || it.content() == "Prüfen…" })
            assertTrue(
                parts(view.copy(queueChoice = "other")).any {
                    it.content().startsWith("Verfügbarkeit")
                }
            )
        }
    }

    @Test
    fun `queue pulse does not extend the leave target beyond the button`() {
        val leave = ClickEvent.runCommand("/leave")
        for (kits in listOf(false, true)) {
            val card = GameCard("bow", "Bow", "Queued", action = leave, play = "Leave")
            val model =
                GameDialogModel(
                    "Game",
                    emptyList(),
                    listOf(card),
                    detail = GameCard("duel", "Duels"),
                    kits = kits,
                    queueChoice = "bow",
                    matchedChoice = "bow",
                )
            val body = GameDialog.render(model)
            val components =
                body.children().filterIsInstance<net.kyori.adventure.text.TextComponent>()
            for (code in 0xE008..0xE00A) assertEquals(
                1,
                components.count {
                    it.content() == code.toChar().toString() && it.clickEvent() == null
                },
            )
            val dots = components.single { it.content() == "\uE008" }
            assertEquals(
                if (kits) "menu/queue_title" else "menu/queue_detail",
                dots.font()?.value(),
            )
            if (!kits) {
                val leaveLabel = components.single { it.content() == "Leave" }
                // A 9px line starts at the button top. Centre the 8px label within 18px.
                assertEquals("menu/concept_label_5", leaveLabel.font()?.value())
            }
            val pulseLine =
                components.takeWhile { it.content() != "\uE008" }.count { it.content() == "\n" }
            // Header ends at 117, then one 9 px gap. Kits reserve their lower line for Leave.
            assertEquals(if (kits) 14 else 16, pulseLine)
            val failure = GameDialog.render(model.copy(status = "Failed"))
            val failureParts =
                failure.children().filterIsInstance<net.kyori.adventure.text.TextComponent>()
            assertTrue(failureParts.any { it.content() == "Failed" })
            assertEquals(1, failureParts.count { it.content() == "\uE008" })
            assertEquals(
                2,
                failureParts.count { it.content() == "\n" } -
                    components.count { it.content() == "\n" },
            )
            val hits = components.filter { it.clickEvent() == leave }
            assertEquals(10, hits.size)
            assertTrue(
                hits.all {
                    it.hoverEvent()?.value() is net.kyori.adventure.text.event.HoverEvent.ShowItem
                }
            )
            assertEquals(
                1,
                components.count {
                    if (kits) it.content() == "\uE00B"
                    else it.content().singleOrNull()?.code in 0xF2B0..0xF2B8
                },
            )
            assertTrue(
                components.none {
                    it.content().singleOrNull()?.code in 0xE7F0..0xE7F8 &&
                        it.color()?.value() == 0xffdc67
                }
            )
        }
    }

    @Test
    fun `offline queue has no button surface and pager disappears on a single page`() {
        val join = ClickEvent.runCommand("/join")
        val card = GameCard("bedwars", "Squads", play = "Offline")
        val m = GameDialogModel("BedWars", emptyList(), listOf(card), detail = card)
        fun faces(view: GameDialogModel) =
            GameDialog.render(view).children().count {
                (it as? net.kyori.adventure.text.TextComponent)?.content()?.singleOrNull()?.code in
                    0xF2B0..0xF2B8
            }
        assertEquals(0, faces(m))
        assertEquals(1, faces(m.copy(cards = listOf(card.copy(action = join, play = "Play")))))
        val overview = m.copy(detail = null, section = "Games")
        val nav = DialogControl("Back", join)
        assertEquals(
            GameDialog.render(overview),
            GameDialog.render(overview.copy(pagination = DialogPagination("1/1", nav, nav))),
        )
    }

    @Test
    fun `goal skeleton reserves the same lines as confirmed progress`() {
        val join = ClickEvent.runCommand("/join")
        val cards = List(6) { GameCard("bedwars", "BedWars", "Squads", action = join) }
        val model =
            GameDialogModel("Games", listOf(DialogTab("All", true)), cards, 2, section = "More")
        for (detail in listOf(null, cards.first())) {
            val view = model.copy(detail = detail)
            val loading = GameDialog.loading(view)
            val ready =
                GameDialog.render(
                    view.copy(
                        detail = detail?.copy(goal = "Wins 0/2   +120 XP"),
                        cards = cards.map { it.copy(goal = "Wins 0/2   +120 XP") },
                    )
                )
            fun lines(body: net.kyori.adventure.text.Component) =
                body.children().count { it == net.kyori.adventure.text.Component.newline() }
            assertEquals(lines(ready), lines(loading))
            assertTrue(ready.children().any { it.clickEvent() == join })
            assertTrue(loading.children().none { it.clickEvent() != null })
            assertTrue(loading.children().any { it.color()?.value() == 0x786c77 })
        }
    }

    @Test
    fun `plain detail keeps a line of space between panorama and queue`() {
        val join = ClickEvent.runCommand("/join")
        val card = GameCard("getdown", "GetDown", action = join, play = "Play")
        val model = GameDialogModel("GetDown", emptyList(), listOf(card), detail = card)
        fun firstHit(view: GameDialogModel) =
            GameDialog.render(view)
                .children()
                .takeWhile { it.clickEvent() != join }
                .count { it == net.kyori.adventure.text.Component.newline() }
        assertEquals(14, firstHit(model))
        assertEquals(16, firstHit(model.copy(detail = card.copy(goal = "Rounds"))))
        assertEquals(16, firstHit(model.copy(status = "Offline")))
        assertEquals(17, firstHit(model.copy(tabs = listOf(DialogTab("All", true)))))
    }

    @Test
    fun `section rule follows the translated label and stays visible across pages and filters`() {
        val model =
            GameDialogModel(
                "Games",
                emptyList(),
                List(7) { GameCard("duel", "Duels") },
                2,
                section = "Weitere Spiele",
            )
        fun count(view: GameDialogModel, color: Int) =
            GameDialog.render(view).children().count {
                it.color()?.value() == color &&
                    (it as? net.kyori.adventure.text.TextComponent)?.content() == "_"
            }
        val strokes = count(model, 0xa4a4a4)
        assertTrue(strokes > 0)
        assertEquals(strokes, count(model, 0xdddddd))
        assertTrue(count(model.copy(section = "More"), 0xa4a4a4) > strokes)
        assertEquals(strokes, count(model.copy(pageIndex = 1), 0xa4a4a4))
        assertEquals(strokes, count(model.copy(featured = 0), 0xa4a4a4))
    }

    @Test
    fun `featured cards stay pinned while other cards occur once`() {
        for (featured in 0..2) for (count in listOf(0, 1, 2, 3, 4, 5, 6, 7, 10, 11, 12)) {
            val first = GameGrid.layout(count, featured, 0)
            val pages = List(first.pageCount) { GameGrid.layout(count, featured, it) }
            val pinned = minOf(count, featured)
            for (page in pages) assertEquals(first.cards.take(pinned), page.cards.take(pinned))
            assertEquals(
                (pinned until count).toList(),
                pages.flatMap { it.cards.drop(pinned) }.map { it.index },
            )
            assertEquals(minOf(count, if (featured == 1) 5 else 6), first.cards.size)
            for (page in pages) {
                assertTrue(count == 0 || page.cards.isNotEmpty())
                for ((i, a) in page.cards.withIndex()) {
                    assertTrue(
                        a.y % 9 == 0 &&
                            a.height % 9 == 0 &&
                            a.x + a.width <= 384 &&
                            a.y + a.height <= page.bodyHeight
                    )
                    assertTrue(
                        page.cards.drop(i + 1).none { b ->
                            b.x < a.x + a.width && b.y < a.y + a.height
                        }
                    )
                }
            }
        }
    }

    @Test
    fun `featured artwork and goal share a click target on every line`() {
        val action = ClickEvent.runCommand("/test")
        val card = GameCard("unknown", "New game", action = action, goal = "Rounds 2/3   +150 XP")
        val body = GameDialog.render(GameDialogModel("Games", emptyList(), listOf(card), 1))
        val lines = mutableSetOf<Int>()
        var line = 0
        for (child in body.children()) {
            if (child == net.kyori.adventure.text.Component.newline()) line++
            if (child.clickEvent() == action) {
                val tip = child.hoverEvent()?.value() as net.kyori.adventure.text.Component
                val marker = tip.children().first() as net.kyori.adventure.text.TextComponent
                assertEquals("grounds:menu/outline", marker.font().toString())
                val chars = (child as net.kyori.adventure.text.TextComponent).content()
                assertEquals("grounds:menu/outline_hit", child.font().toString())
                assertEquals(2, chars.length)
                assertEquals(chars.first(), chars.last())
                val row = (line - 8) * 9 + chars.first().code - 0xE010
                assertEquals((0..7).map { 0xE010 + row * 8 + it }, marker.content().map { it.code })
                assertEquals(
                    (DialogFont.HINT.fit("New game", 511, false).runs.sumOf { it.advance } shl
                        15) or (9 shl 9) or (24 shl 3) or 2,
                    marker.color()?.value(),
                )
                assertTrue(lines.add(row))
                if (row % 9 != 8) assertTrue(lines.add(row + 1))
            }
        }
        assertEquals((0 until 117).toSet(), lines)
        assertTrue(
            body.children().any {
                it.color() == net.kyori.adventure.text.format.TextColor.color(0xbfff45)
            }
        )
    }

    @Test
    fun `only overview artwork gets an outline and buttons match selector hits`() {
        val button = ClickEvent.runCommand("/button")
        val choose = ClickEvent.runCommand("/choose")
        val card = GameCard("bedwars", "BedWars", "Squads", choose, hover = "Defend your bed")
        val model =
            GameDialogModel(
                "Games",
                listOf(DialogTab("All", false, button)),
                listOf(card),
                controls = listOf(DialogControl("Back", button)),
            )
        for (detail in listOf(null, card)) {
            val children = GameDialog.render(model.copy(detail = detail)).children()
            val buttons = children.filter { it.clickEvent() == button }
            assertTrue(
                buttons.isNotEmpty() &&
                    buttons.all {
                        it.hoverEvent()?.value() is
                            net.kyori.adventure.text.event.HoverEvent.ShowItem
                    }
            )
            val cards = children.filter { it.clickEvent() == choose }
            assertTrue(cards.isNotEmpty())
            for (hit in cards) {
                val tooltip = hit.hoverEvent()?.value() as net.kyori.adventure.text.Component
                assertEquals(
                    detail == null,
                    tooltip.children().any { it.font()?.toString() == "grounds:menu/outline" },
                )
            }
        }
    }

    @Test
    fun `overview and detail dialogs preserve their actions`() {
        val action = ClickEvent.runCommand("/test")
        val cards =
            List(9) {
                GameCard(
                    "bedwars",
                    "BedWars",
                    "Squads",
                    action,
                    "Daily",
                    "Rounds 2/3   +150 XP",
                    "Play",
                )
            }
        val model =
            GameDialogModel(
                "Games",
                List(3) { DialogTab("Test", it == 0, action) },
                cards,
                2,
                controls = listOf(DialogControl("Back", action)),
            )
        assertEquals(9, GameGrid.detail(cards, true, 0).cards.size)
        assertEquals(
            6,
            GameGrid.detail(cards.map { it.copy(title = "Long translated kit name") }, true, 0)
                .cards
                .size,
        )
        for (dialog in
            listOf(
                model,
                model.copy(detail = cards.first(), kits = true, status = "Ranked"),
                model.copy(detail = cards.first(), tabs = emptyList()),
            )) {
            val body = GameDialog.render(dialog)
            assertTrue(body.children().any { it.clickEvent() == action })
        }
    }
}
