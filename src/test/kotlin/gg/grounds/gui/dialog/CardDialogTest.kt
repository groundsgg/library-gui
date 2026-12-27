package gg.grounds.gui.dialog

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.event.ClickEvent

class CardDialogTest {
    @Test
    fun `apostrophes share the surrounding bitmap font and baseline`() {
        for (font in DialogFont.entries) {
            val text = font.fit("Online player’s name", 228, false)
            assertFalse(text.runs.single().vanilla)
            assertEquals("Online player's name", text.runs.single().content)
        }
    }

    @Test
    fun `only the current page and enabled controls carry actions`() {
        val cards = (1..9).map { DialogCard("Lobby $it", "–", it == 2, action("lobby$it")) }
        val model =
            DialogModel(
                "Sélectionner un salon",
                listOf(
                    DialogTab("Salons", true, action("activeTab")),
                    DialogTab("Régions", false, action("regions")),
                ),
                cards,
                pagination = DialogPagination("1 / 2", control("previous"), control("next")),
                done = control("done"),
            )

        val firstPage = CardDialog.render(model)
        assertEquals(
            (listOf(1) + (3..8)).map { action("lobby$it") }.toSet() +
                setOf(action("regions"), action("next"), action("done")),
            events(firstPage),
        )
        assertTrue(texts(firstPage).any { it == "–" })

        val lastPage = CardDialog.render(model.copy(pageIndex = 99))
        assertEquals(
            setOf(action("lobby9"), action("regions"), action("previous"), action("done")),
            events(lastPage),
        )
        assertTrue(texts(lastPage).any { it == "Lobby 9" })
        assertFalse(texts(lastPage).any { it == "Lobby 8" })
    }

    @Test
    fun `empty error state exposes refresh and done`() {
        val model =
            DialogModel(
                "Lobby-Auswahl",
                emptyList(),
                emptyList(),
                status = DialogStatus("Versuche es erneut.", control("retry")),
                pagination = DialogPagination("1 / 1", control("previous"), control("next")),
                done = control("done"),
            )

        val body = CardDialog.render(model)
        assertTrue(texts(body).any { it == "Versuche es erneut." })
        assertEquals(setOf(action("retry"), action("done")), events(body))
    }

    @Test
    fun `long accented labels fit without extending the hit area`() {
        val longLabel = "Régions d’hébergement disponibles ".repeat(20)
        val short = DialogCard("Lobby", "Du bist hier", action = action("join"))
        val model = DialogModel("Lobby-Auswahl", emptyList(), listOf(short), done = control("done"))
        val regular = CardDialog.render(model)
        val long =
            CardDialog.render(
                model.copy(title = longLabel, cards = listOf(short.copy(title = longLabel)))
            )

        val labels = texts(long)
        assertFalse(labels.any { it == longLabel })
        assertTrue(labels.any { it.startsWith("Régions") })
        assertTrue(labels.any { it == "…" })
        assertEquals(hitStrips(regular), hitStrips(long))
    }

    @Test
    fun `click strips cover only each card's own rows and columns`() {
        val (left, right, last) =
            listOf("left", "right", "last").map { DialogCard(it, "", action = action(it)) }
        val model = DialogModel("Lobby-Auswahl", emptyList(), listOf(left, right, last))
        val body = CardDialog.render(model)

        assertEquals(action("left"), clickAt(body, 6, 108))
        assertEquals(action("left"), clickAt(body, 188, 143))
        assertEquals(null, clickAt(body, 189, 108))
        assertEquals(null, clickAt(body, 194, 143))
        assertEquals(action("right"), clickAt(body, 195, 108))
        assertEquals(action("right"), clickAt(body, 377, 143))
        assertEquals(null, clickAt(body, 378, 108))
        assertEquals(action("last"), clickAt(body, 6, 144))
        assertEquals(null, clickAt(body, 195, 144))
        assertEquals(null, clickAt(body, 6, 180))
    }

    @Test
    fun `later background rows cannot cover pager retry or done labels`() {
        val pages = List(17) { DialogCard("Lobby $it", "24 Spieler") }
        val model =
            DialogModel(
                "Lobby-Auswahl",
                listOf(
                    DialogTab("Lobbys", true, icon = DialogIcon.GENERAL),
                    DialogTab("Regionen", false, action("regions"), DialogIcon.REGION),
                ),
                pages,
                pagination = DialogPagination("Seite", control("Zurück"), control("Weiter")),
                done = control("Fertig"),
            )
        for (page in 0..2) {
            val body = CardDialog.render(model.copy(pageIndex = page))
            val footer =
                CardGrid.CONTENT_TOP + CardGrid.layout(pages.size, page).rows * CardGrid.ROW_HEIGHT
            assertClear(body, footer, 54)
            assertEquals(0x101010, parts(body).first { it.content() == "Lobbys" }.color()?.value())
            assertEquals(action("regions"), clickAt(body, 250, 85))
        }
        val empty =
            CardDialog.render(
                model.copy(cards = emptyList(), status = DialogStatus("Leer", control("Erneut")))
            )
        assertClear(empty, CardGrid.CONTENT_TOP, 63)
    }

    @Test
    fun `selector tabs use dedicated icons and inactive directions have no button face`() {
        val model =
            DialogModel(
                "Lobby-Auswahl",
                listOf(
                    DialogTab("Lobbys", true, icon = DialogIcon.LOBBY),
                    DialogTab("Regionen", false, action("regions"), DialogIcon.GLOBE),
                ),
                List(9) { DialogCard("Lobby", "12 Spieler") },
                pagination = DialogPagination("1 / 2", control("previous"), control("next")),
            )
        for (page in 0..1) {
            val nodes = parts(CardDialog.render(model.copy(pageIndex = page)))
            assertEquals(
                listOf(0xe004, 0xe014), // Both icons sit four pixels below the line-aligned square.
                nodes
                    .filter { it.font()?.value() == "menu/selector" }
                    .map { it.content().single().code },
            )
            assertEquals(0xDADADA, nodes.single { it.content() == "\uf2b5" }.color()?.value())
            val active = if (page == 0) "next" else "previous"
            val inactive = if (page == 0) "previous" else "next"
            assertEquals(0xF3F0EA, nodes.single { it.content() == active }.color()?.value())
            assertEquals(0x505050, nodes.single { it.content() == inactive }.color()?.value())
            assertEquals(0x333333, nodes.single { it.content() == "1 / 2" }.color()?.value())
        }
    }

    @Test
    fun `ticket stamps respect selection and leave plain cards alone`() {
        val cards =
            listOf(
                DialogCard("A", "", ticket = TicketStamp.LOBBY),
                DialogCard("B", "", ticket = TicketStamp.EUROPE),
                DialogCard(
                    "Amérique du Nord",
                    "",
                    selected = true,
                    ticket = TicketStamp.NORTH_AMERICA,
                ),
                DialogCard("D", ""),
            )
        val nodes = parts(CardDialog.render(DialogModel("Test", emptyList(), cards)))
        assertTrue(nodes.any { it.content() == "Amérique du Nord" })
        assertEquals(
            listOf(0xe020, 0xe005, 0xe020, 0xe057, 0xe030, 0xe068, 0xe0b7),
            nodes
                .filter { it.font()?.value() == "menu/selector" }
                .map { it.content().single().code },
        )
    }

    @Test
    fun `centered loading text keeps its dots on the same baseline`() {
        val body =
            CardDialog.render(
                DialogModel(
                    "Lobby",
                    emptyList(),
                    emptyList(),
                    status = DialogStatus("Loading …"),
                    reserveFullPage = true,
                )
            )
        assertTrue(
            parts(body).any {
                it.content() == "Loading ..." &&
                    it.font()?.value()?.startsWith("menu/concept_hint_") == true
            }
        )
    }

    @Test
    fun `reserved page keeps controls anchored through empty partial and full pages`() {
        val model =
            DialogModel(
                "Lobby",
                emptyList(),
                emptyList(),
                pagination = DialogPagination("page", control("prev"), control("next")),
                done = control("done"),
                reserveFullPage = true,
            )
        val footer = CardGrid.CONTENT_TOP + 4 * CardGrid.ROW_HEIGHT
        for ((count, page) in
            listOf(0 to 0, 1 to 0, 6 to 0, 8 to 0, 9 to 0, 9 to 1, 17 to 1, 17 to 2)) {
            val body =
                CardDialog.render(
                    model.copy(
                        cards = List(count) { DialogCard("Lobby", "", action = action("join")) },
                        pageIndex = page,
                        status = if (count == 0) DialogStatus("Loading", control("retry")) else null,
                    )
                )
            assertEquals(35, texts(body).count { it == "\n" } + 1)
            if (count == 0) {
                val middle = (CardGrid.CONTENT_TOP + footer) / 2
                assertEquals(null, clickAt(body, 155, CardGrid.CONTENT_TOP + 20))
                assertEquals(action("retry"), clickAt(body, 155, middle))
                assertEquals(action("retry"), clickAt(body, 155, middle + 17))
                assertEquals(null, clickAt(body, 155, middle + 18))
            }
            assertEquals(action("done"), clickAt(body, 155, footer + 28))
            for (offset in listOf(5, 14, 22)) {
                assertEquals(
                    if (page > 0) action("prev") else null,
                    clickAt(body, 50, footer + offset),
                )
                assertEquals(
                    if ((page + 1) * 8 < count) action("next") else null,
                    clickAt(body, 300, footer + offset),
                )
            }
            assertEquals(null, clickAt(body, 300, footer + 27))
            assertEquals(
                if ((page + 1) * 8 < count) action("next") else null,
                clickAt(body, 300, footer + 1),
            )
            if (count <= 1 || page == 2) assertEquals(null, clickAt(body, 30, footer - 1))
        }
    }

    @Test
    fun `hub hit strips end at the visible controls and never bridge the gaps`() {
        val body =
            HubDialog.render(
                "Spielen",
                control("games"),
                listOf(
                    GameCard("bedwars", "BedWars", action = action("bed")),
                    GameCard("duel", "Duelle", action = action("duel")),
                ),
                "Community",
                DialogCard("Freunde", "", action = action("friends")),
                DialogCard("Party", "", action = action("party")),
                DialogCard("Lobby", "", action = action("lobby")),
                2,
                control("profile"),
                control("settings"),
                navigation = DialogNavigation(control("close")),
            )
        fun check(key: String, x: Int, y: Int, w: Int, h: Int) {
            for (px in listOf(x, x + w - 1)) for (py in listOf(y, y + h - 1)) assertEquals(
                action(key),
                clickAt(body, px, py),
                key,
            )
            for (px in listOf(x - 1, x + w)) assertEquals(null, clickAt(body, px, y + h / 2), key)
            for (py in listOf(y - 1, y + h)) assertEquals(null, clickAt(body, x + w / 2, py), key)
        }
        check("close", 353, 9, 18, 18)
        assertEquals(null, clickAt(body, 20, 18))
        check("games", 300, 40, 78, 18)
        check("bed", 6, 63, 183, 81)
        check("duel", 195, 63, 183, 81)
        check("friends", 6, 180, 183, 36)
        check("party", 195, 180, 183, 36)
        check("lobby", 6, 225, 372, 36)
        assertEquals(null, clickAt(body, 192, 288))
        check("profile", 314, 269, 28, 28)
        check("settings", 346, 269, 28, 28)
    }

    @Test
    fun `current world and labels are inert while the region square is active`() {
        val cards = List(9) { DialogCard("Lobby", "", it == 0, action("join$it")) }
        val model =
            DialogModel(
                "Lobby",
                listOf(
                    DialogTab("Lobbys", true, icon = DialogIcon.LOBBY),
                    DialogTab("Regionen", false, action("map"), DialogIcon.GLOBE),
                ),
                cards,
            )
        val body = CardDialog.renderLobbies(model, (1..9).toList())
        assertEquals(action("map"), clickAt(body, 250, 57))
        assertEquals(null, clickAt(body, 250, 85))
        assertEquals(null, clickAt(body, 90, 120))
        assertEquals(action("join1"), clickAt(body, 220, 120))
        assertFalse(action("join8") in events(body))
    }

    @Test
    fun `a single region uses a heading with no dead tab and keeps gaps inert`() {
        val cards = List(9) { DialogCard("Lobby", "", false, action("join$it")) }
        val model =
            DialogModel(
                "Lobby",
                listOf(DialogTab("Europa", true, icon = DialogIcon.LOBBY)),
                cards,
                reserveFullPage = true,
            )
        val body = CardDialog.renderLobbies(model, (1..9).toList())
        assertEquals(null, clickAt(body, 90, 54))
        assertEquals(action("join0"), clickAt(body, 90, 72))
        assertEquals(null, clickAt(body, 90, 108))
        assertEquals(null, clickAt(body, 90, 116))
        assertEquals(action("join2"), clickAt(body, 90, 117))
        val last = CardDialog.renderLobbies(model.copy(pageIndex = 1), (1..9).toList())
        assertEquals(action("join8"), clickAt(last, 90, 72))
        assertEquals(null, clickAt(last, 90, 117))
    }

    @Test
    fun `social navigation links inactive icons and captions but leaves gaps inert`() {
        val body =
            HubDialog.people(
                "Friends",
                emptyList(),
                emptyList(),
                "Empty",
                "Actions",
                emptyList(),
                tabs =
                    linkedMapOf(
                        HubDialog.SocialTab.FRIENDS to DialogControl("Friends"),
                        HubDialog.SocialTab.REQUESTS to
                            DialogControl("Requests", action("requests")),
                        HubDialog.SocialTab.SENT to DialogControl("Sent", action("sent")),
                    ),
            )
        assertEquals(null, clickAt(body, 72, 45))
        assertEquals(null, clickAt(body, 178, 44))
        assertEquals(action("requests"), clickAt(body, 178, 45))
        assertEquals(action("requests"), clickAt(body, 205, 72))
        assertEquals(null, clickAt(body, 206, 45))
        assertEquals(null, clickAt(body, 192, 73))
        assertEquals(action("sent"), clickAt(body, 312, 45))
        assertEquals(action("requests"), clickAt(body, 192, 82))
        assertEquals(null, clickAt(body, 72, 82))
        assertEquals(null, clickAt(body, 252, 82))
    }

    @Test
    fun `profile favourites share column and row gaps with player cards`() {
        val body =
            HubDialog.profile(
                "Finn",
                net.kyori.adventure.text.`object`.ObjectContents.playerHead()
                    .id(java.util.UUID.randomUUID())
                    .build(),
                "Online",
                "",
                "Games",
                List(3) {
                    if (it == 2)
                        GameCard("survivalgames", "SurvivalGames", action = action("game2"))
                    else GameCard("bedwars", "BedWars", action = action("game$it"))
                },
                "Time",
                emptyList(),
                "Actions",
                emptyList(),
                emptySet(),
            )
        assertEquals(null, clickAt(body, 20, 170))
        assertEquals(action("game0"), clickAt(body, 105, 171))
        for (x in 106..111) assertEquals(null, clickAt(body, x, 171))
        assertEquals(action("game1"), clickAt(body, 112, 171))
        for (y in 207..215) assertEquals(null, clickAt(body, 20, y))
        assertEquals(action("game2"), clickAt(body, 20, 216))
        val tooltip =
            hitStrips(body).first { it.clickEvent() == action("game2") }.hoverEvent()!!.value()
                as Component
        assertTrue("SurvivalGames" in texts(tooltip))
    }

    @Test
    fun `profile actions only use icon targets and keep their tooltips`() {
        val body =
            HubDialog.profile(
                "Finn",
                net.kyori.adventure.text.`object`.ObjectContents.playerHead()
                    .id(java.util.UUID.randomUUID())
                    .build(),
                "Online",
                "",
                "Games",
                emptyList(),
                "Time",
                emptyList(),
                "Actions",
                listOf(control("message"), control("invite"), control("remove")),
                setOf("remove"),
                icons =
                    mapOf(
                        "message" to HubDialog.ProfileIcon.MESSAGE,
                        "invite" to HubDialog.ProfileIcon.INVITE,
                        "remove" to HubDialog.ProfileIcon.REMOVE,
                    ),
            )
        assertEquals(null, clickAt(body, 170, 166))
        assertEquals(null, clickAt(body, 260, 166))
        assertFalse("message" in texts(body))
        assertEquals(null, clickAt(body, 280, 166))
        for ((i, key) in listOf("message", "invite", "remove").withIndex()) {
            val x = 54 + i * 124
            val tooltip =
                hitStrips(body).first { it.clickEvent() == action(key) }.hoverEvent()!!.value()
                    as Component
            assertTrue(key in texts(tooltip))
            assertEquals(action(key), clickAt(body, x, 152))
            assertEquals(action(key), clickAt(body, x + 27, 179))
            assertEquals(null, clickAt(body, x + 28, 166))
            assertEquals(null, clickAt(body, x, 180))
        }
    }

    @Test
    fun `party footer keeps invite and disband inside separate icon squares`() {
        val body =
            HubDialog.people(
                "Party",
                List(4) { DialogCard("Name", "") },
                List(4) { 1 },
                "",
                "Actions",
                listOf(control("invite"), control("disband")),
                tabs = mapOf(HubDialog.SocialTab.PARTY to DialogControl("Party")),
                danger = setOf("disband"),
            )
        assertEquals(action("invite"), clickAt(body, 160, 197))
        assertEquals(action("invite"), clickAt(body, 187, 224))
        assertEquals(null, clickAt(body, 188, 210))
        assertEquals(action("disband"), clickAt(body, 330, 210))
        assertEquals(null, clickAt(body, 345, 210))
        assertEquals(action("disband"), clickAt(body, 346, 197))
        assertEquals(action("disband"), clickAt(body, 373, 224))
        assertEquals(null, clickAt(body, 374, 210))
        assertEquals(null, clickAt(body, 360, 225))
    }

    @Test
    fun `partial pages keep navigation anchored without stale player targets`() {
        val pager = DialogPagination("Page", control("previous"), control("next"))
        fun roster(size: Int) =
            HubDialog.people(
                "Friends",
                List(size) { DialogCard("Name", "", action = action("player$it")) },
                List(size) { 0 },
                "",
                "Actions",
                listOf(control("refresh")),
                pager = pager,
            )
        val full = roster(6)
        val partial = roster(1)
        assertEquals(action("player5"), clickAt(full, 200, 140))
        assertEquals(null, clickAt(partial, 200, 140))
        for (page in listOf(full, partial)) {
            assertEquals(action("previous"), clickAt(page, 10, 180))
            assertEquals(action("next"), clickAt(page, 300, 180))
            assertEquals(action("refresh"), clickAt(page, 180, 225))
        }
        fun lines(body: Component) = texts(body).count { it == "\n" }
        assertEquals(lines(full), lines(partial))
        val cards = List(7) { GameCard("bedwars", "Game", "") }
        for (featured in 0..2) {
            val model = GameDialogModel("Games", emptyList(), cards, featured, pagination = pager)
            assertEquals(
                lines(GameDialog.render(model)),
                lines(GameDialog.render(model.copy(pageIndex = 1))),
            )
        }
        val model =
            GameDialogModel(
                "Detail",
                emptyList(),
                cards,
                detail = cards.first(),
                pagination = pager,
            )
        assertEquals(
            lines(GameDialog.render(model)),
            lines(GameDialog.render(model.copy(pageIndex = 2))),
        )
    }

    private fun assertClear(body: Component, top: Int, height: Int) {
        var y = 0
        for (part in parts(body)) {
            if (part.content() == "\n") y += 9
            if (y in top until top + height && y !in listOf(top, top + height - 27)) {
                assertFalse(
                    part.font()?.value() == "menu/art" &&
                        part.content().first().code in setOf(0xe5a0, 0xe7f0),
                    "Background overpaint at $y",
                )
            }
        }
    }

    private fun clickAt(body: Component, x: Int, y: Int): ClickEvent<*>? {
        var line = 0
        var cursor = 0
        val targetLine = y / 9
        for (part in parts(body)) {
            if (part.content() == "\n") {
                line++
                cursor = 0
                continue
            }
            if (line !in targetLine - 1..targetLine) continue
            if (part.font()?.value() == "menu/space") {
                for (glyph in part.content()) {
                    cursor +=
                        if (glyph.code < 0xF820) -(1 shl (glyph.code - 0xF800))
                        else 1 shl (glyph.code - 0xF820)
                }
                continue
            }
            val action = part.clickEvent() ?: continue
            if (part.font()?.value() == "menu/nav_hit") {
                val row = (line + 1) * 9 + part.content().single().code - 0xe000
                if (y == row && x in cursor until cursor + 18) return action
                cursor += 18
                continue
            }
            if (part.font()?.value() in listOf("menu/control_hit", "menu/outline_hit")) {
                val glyph = part.content().first().code - 0xE000
                val widths =
                    if (part.font()?.value() == "menu/control_hit")
                        listOf(36, 78, 80, 94, 96, 108, 144, 28, 100, 183, 186)
                    else listOf(183, 186)
                val width = widths[glyph / 16] * part.content().length
                val top = (line + 1) * 9 + (glyph % 16) % 9
                val height = if (glyph % 16 >= 8) 1 else 2
                if (y in top until top + height && x in cursor until cursor + width) return action
                cursor += width
                continue
            }
            val bit = (part.content().single().code - 0xE070) / 16
            val width = 1 shl bit
            if (line == targetLine && x in cursor until cursor + width) return action
            cursor += width + 1
        }
        return null
    }

    private fun control(key: String) = DialogControl(key, action(key))

    private fun action(key: String) = ClickEvent.runCommand("/test $key")

    private fun parts(body: Component) = body.children().filterIsInstance<TextComponent>()

    private fun texts(body: Component) = parts(body).map { it.content() }

    private fun events(body: Component) = parts(body).mapNotNull { it.clickEvent() }.toSet()

    private fun hitStrips(body: Component) = parts(body).filter { it.clickEvent() != null }
}
