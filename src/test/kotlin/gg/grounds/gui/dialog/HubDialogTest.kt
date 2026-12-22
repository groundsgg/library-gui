package gg.grounds.gui.dialog

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import net.kyori.adventure.text.ObjectComponent
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.`object`.ObjectContents

class HubDialogTest {
    @Test
    fun `home renders only the supplied targets at every recommendation count`() {
        val head = ObjectContents.playerHead().id(UUID.randomUUID()).hat(true).build()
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
                    head,
                )
            val face = result.children().filterIsInstance<ObjectComponent>().single()
            val targets = result.children().filter { it.clickEvent() != null }
            assertTrue(targets.all { it.hoverEvent() != null })
            assertEquals(head, face.contents())
            assertEquals(count * 45, targets.count { it.font()?.value() == "menu/outline_hit" })
            assertEquals(0xfefdfa, face.color()?.value())
            assertEquals(null, face.clickEvent())
            assertEquals(
                actions.take(6 + count).toSet(),
                result.children().mapNotNull { it.clickEvent() }.toSet(),
            )
        }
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
