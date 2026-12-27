package gg.grounds.gui.dialog

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.ObjectComponent
import net.kyori.adventure.text.TextComponent
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.`object`.ObjectContents
import net.minestom.server.adventure.MinestomDataComponentValue

class HubDialogTest {
    @Test
    fun `current lobby keeps the player count and location together`() {
        for (detail in
            listOf(
                "12 players · You are here",
                "12 Spieler · Du bist hier",
                "12 jugadores · Estás aquí",
                "12 joueurs · Tu es ici",
            )) {
            val model =
                DialogModel(
                    "Lobby",
                    listOf(DialogTab("Region", true)),
                    listOf(DialogCard("Lobby 2", detail, true)),
                )
            val body = CardDialog.renderLobbies(model, listOf(2))
            assertTrue(
                body.children().filterIsInstance<TextComponent>().any { it.content() == detail },
                detail,
            )
        }
    }

    @Test
    fun `community cards align titles and status lines across locales and counts`() {
        val button = DialogControl("All")
        for ((friends, party, status) in
            listOf(
                Triple("Friends", "Party", "Invitations"),
                Triple("Freunde", "Party", "4 Mitglieder · 1 Einladung"),
                Triple("Amis", "Groupe", "4 membres · 1 invitation"),
                Triple("Amigos", "Grupo", "4 miembros · 1 invitación"),
            )) {
            val result =
                HubDialog.render(
                    "Play",
                    button,
                    emptyList(),
                    "Community",
                    DialogCard(friends, "0 online"),
                    DialogCard(party, status),
                    DialogCard("Switch lobby", "Lobby 1"),
                    1,
                    button,
                    button,
                )
            var row = 0
            val positions = mutableMapOf<String, Int>()
            for (part in result.children().filterIsInstance<TextComponent>()) {
                if (part.content() == "\n") row++
                val font = part.font()?.value() ?: continue
                if (font.startsWith("menu/concept_"))
                    positions[part.content()] = row * 9 + font.last().digitToInt()
            }
            assertEquals(63 - positions.getValue("Play"), 90 - positions.getValue("Community"))
            assertEquals(96, positions[friends])
            assertEquals(positions[friends], positions[party])
            assertEquals(positions["0 online"], positions[status])
            assertTrue(positions.getValue(status) in 112..113)
            assertEquals(141, positions["Switch lobby"])
            assertEquals(157, positions["Lobby 1"])
        }
    }

    @Test
    fun `both confirmation outlines use the full dialog coordinates`() {
        val buttons =
            listOf("Cancel", "Remove").map { DialogControl(it, ClickEvent.runCommand("/$it")) }
        for (modal in listOf(false, true)) {
            val body =
                HubDialog.people(
                    "Remove",
                    emptyList(),
                    emptyList(),
                    "Remove Finn?",
                    "",
                    buttons,
                    modal = modal,
                )
            val rows = if (modal) 19 else 14
            assertEquals(rows - 1, body.children().count { it == Component.newline() })
            buttons.forEachIndexed { index, button ->
                val hits = body.children().filter { it.clickEvent() == button.action }
                assertTrue(hits.isNotEmpty())
                for (hit in hits) {
                    val hover = hit.hoverEvent()!!.value() as HoverEvent.ShowItem
                    val item =
                        hover.dataComponents().getValue(Key.key("minecraft", "item_name"))
                            as MinestomDataComponentValue
                    val payload = (item.value() as Component).color()!!.value()
                    assertEquals(6 + 189 * index, payload ushr 15)
                    assertEquals(if (modal) 135 else 90, (payload ushr 6) and 511)
                    assertEquals(rows, payload and 63)
                }
            }
        }
    }

    @Test
    fun `popup retains the last frame row after feedback but discards background actions`() {
        val canvas = DialogCanvas(324)
        canvas.titleBar(
            "Friends",
            DialogNavigation(DialogControl("Close", ClickEvent.runCommand("/close"))),
        )
        canvas.art(DialogArt.BOTTOM_RIGHT, 374, 315)
        val layer = requireNotNull(canvas.backdrop()).title().children()
        assertTrue(layer.any { it.font()?.value() == "popup/35/menu/art" })
        assertTrue(layer.none { it.clickEvent() != null || it.hoverEvent() != null })
        assertEquals(null, DialogCanvas(49 * 9).backdrop())
    }

    @Test
    fun `title bar keeps back optional and both controls confined to two lines`() {
        val close = DialogControl("Close", ClickEvent.runCommand("/close"))
        val back = DialogControl("Back", ClickEvent.runCommand("/back"))
        for (previous in listOf(null, back)) {
            val canvas = DialogCanvas(36, interactive = false)
            canvas.titleBar("Grounds", DialogNavigation(close, previous))
            val clicks = canvas.render().children().filter { it.clickEvent() != null }
            assertTrue(clicks.all { it.hoverEvent() != null })
            assertTrue(clicks.all { it.font()?.value() == "menu/nav_hit" })
            assertEquals(18, clicks.count { it.clickEvent() == close.action })
            assertEquals(
                if (previous == null) 0 else 18,
                clicks.count { it.clickEvent() == back.action },
            )
        }
    }

    @Test
    fun `home renders only the supplied targets at every recommendation count`() {
        val actions = List(8) { ClickEvent.runCommand("/open$it") }
        fun card(i: Int) = DialogCard("Lobby", "Europa", action = actions[i])
        fun button(i: Int) = DialogControl("Button", actions[i])
        for (count in 0..2) {
            val result =
                HubDialog.render(
                    "Spielen",
                    button(0),
                    List(count) { GameCard("bedwars", "BedWars", action = actions[it + 6]) },
                    "Community",
                    card(1),
                    card(2),
                    card(3),
                    2,
                    button(4),
                    button(5),
                )
            assertTrue(result.children().none { it is ObjectComponent })
            val targets = result.children().filter { it.clickEvent() != null }
            assertTrue(targets.all { it.hoverEvent() != null })
            for (action in actions.slice(4..5)) {
                // The first pixel ends a line, then three complete 9px lines follow.
                assertEquals(16, targets.count { it.clickEvent() == action })
            }
            assertEquals(count * 45, targets.count { it.font()?.value() == "menu/outline_hit" })
            assertEquals(
                actions.take(6 + count).toSet(),
                result.children().mapNotNull { it.clickEvent() }.toSet(),
            )
        }
    }

    @Test
    fun `pack avatars skip native player textures on both lists and profiles`() {
        val head = ObjectContents.playerHead().id(UUID.randomUUID()).build()
        val list =
            HubDialog.people(
                "Party",
                listOf(DialogCard("Finn", "Member")),
                listOf(1),
                "",
                "",
                emptyList(),
                listOf(head),
                packAvatars = true,
            )
        val profile =
            HubDialog.profile(
                "Finn",
                head,
                "",
                "",
                "",
                emptyList(),
                "",
                emptyList(),
                "",
                emptyList(),
                emptySet(),
                packAvatars = true,
            )
        for (page in listOf(list, profile)) assertTrue(
            page.children().none { it is ObjectComponent }
        )
    }

    @Test
    fun `six native heads keep card order and do not add click targets`() {
        val heads = List(6) { ObjectContents.playerHead().id(UUID.randomUUID()).hat(true).build() }
        val cards =
            List(6) {
                DialogCard("Player$it", "Member", action = ClickEvent.runCommand("/open$it"))
            }
        val result =
            HubDialog.people("Party", cards, List(6) { 1 }, "", "Actions", emptyList(), heads)
        val faces = result.children().filterIsInstance<ObjectComponent>()
        assertEquals(heads, faces.map { it.contents() })
        assertEquals(setOf(0xfefdfb), faces.map { it.color()?.value() }.toSet())
        assertEquals(
            cards.map { it.action }.toSet(),
            result.children().mapNotNull { it.clickEvent() }.toSet(),
        )
    }

    @Test
    fun `profile renders the portrait and only visible games and actions`() {
        val head = ObjectContents.playerHead().id(UUID.randomUUID()).hat(true).build()
        val remove = DialogControl("Remove", ClickEvent.runCommand("/remove"))
        val games =
            List(4) { GameCard("bedwars", "BedWars", action = ClickEvent.runCommand("/game$it")) }
        for (count in 0..4) {
            val result =
                HubDialog.profile(
                    "Finn",
                    head,
                    "Online",
                    "",
                    "Games",
                    games.take(count),
                    "Time",
                    if (count == 0) emptyList() else listOf("Total" to "1 h"),
                    "Actions",
                    listOf(remove),
                    setOf(remove.label),
                )
            val face = result.children().filterIsInstance<ObjectComponent>().single()
            val targets = result.children().filter { it.clickEvent() != null }
            assertTrue(targets.all { it.hoverEvent() != null })
            assertEquals(head, face.contents())
            assertEquals(0xfefdfc, face.color()?.value())
            assertEquals(null, face.clickEvent())
            assertEquals(
                setOf(checkNotNull(remove.action)) +
                    games.take(minOf(count, 3)).mapNotNull { it.action },
                result.children().mapNotNull { it.clickEvent() }.toSet(),
            )
        }
    }
}
