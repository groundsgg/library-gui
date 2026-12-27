package gg.grounds.gui.dialog

import gg.grounds.gui.layout.Rect
import net.kyori.adventure.key.Key
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.event.HoverEvent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.ShadowColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.text.`object`.PlayerHeadObjectContents
import net.minestom.server.adventure.MinestomDataComponentValue.dataComponentValue

private val CAPTION_SHADOW = ShadowColor.shadowColor(0xE5100B15.toInt())
private val ART_FONT = Key.key("grounds", "menu/art")
private val SELECTOR_FONT = Key.key("grounds", "menu/selector")
private val CURRENT_ART_FONT = Key.key("grounds", "menu/current_art")

/** The Settings pack's existing glyphs, with offsets selected by a 0..8 pixel glyph variant. */
internal enum class DialogArt(
    private val code: Int,
    val width: Int,
    val height: Int,
    private val font: Key = ART_FONT,
) {
    CLOSE(0xF280, 18, 18),
    HEADER(0xF1E0, 9, 27),
    HEADER_EDGE(0xF1F0, 1, 27),
    TOP(0xF220, 9, 9),
    TOP_EDGE(0xF230, 1, 9),
    TOP_LEFT(0xF240, 9, 9),
    TOP_RIGHT(0xF250, 9, 9),
    BOTTOM(0xE960, 9, 9),
    BOTTOM_EDGE(0xF160, 1, 9),
    BOTTOM_LEFT(0xEA00, 9, 9),
    BOTTOM_RIGHT(0xEA10, 9, 9),
    LEFT(0xE970, 3, 9),
    RIGHT(0xE980, 3, 9),
    NAVIGATION(0xF170, 9, 72),
    NAVIGATION_EDGE(0xF180, 1, 72),
    FILL(0xE5A0, 9, 9),
    FILL_EDGE(0xE7F0, 1, 9),
    FOOTER_FILL(0xE850, 9, 27),
    FOOTER_EDGE(0xE860, 1, 27),
    STATUS_FILL(0xE8F0, 9, 36),
    STATUS_EDGE(0xE900, 1, 36),
    CARD(0xF300, 9, 36),
    CARD_EDGE(0xF310, 1, 36),
    TAB(0xE8C0, 144, 18),
    TAB_SELECTED(0xE8D0, 144, 18),
    TAB_SQUARE(0xF680, 28, 28),
    TAB_SQUARE_SELECTED(0xF690, 28, 28),
    CONTROL(0xF2B0, 96, 18),
    KIT_LEAVE(0xE00B, 80, 15, Key.key("grounds", "menu/outline")),
    CHECK(0xE200, 6, 7, CURRENT_ART_FONT),
    TICKET(0xE020, 183, 36, SELECTOR_FONT),
    CURRENT_TICKET(0xE030, 183, 36, SELECTOR_FONT),
    CURRENT_LOBBY(0xE040, 183, 36, SELECTOR_FONT),
    EUROPE(0xE050, 30, 16, SELECTOR_FONT),
    NORTH_AMERICA(0xE060, 30, 15, SELECTOR_FONT),
    ASIA(0xE070, 31, 18, SELECTOR_FONT),
    SOUTH_AMERICA(0xE080, 15, 22, SELECTOR_FONT),
    AFRICA(0xE090, 21, 22, SELECTOR_FONT),
    OCEANIA(0xE0A0, 29, 20, SELECTOR_FONT),
    TICKET_SEAL(0xE0B0, 16, 16, SELECTOR_FONT),
    CLOCK(0xE000, 20, 20, SELECTOR_FONT),
    GLOBE(0xE010, 20, 20, SELECTOR_FONT),
    FRIENDS(0xE020, 24, 24, CURRENT_ART_FONT),
    REQUESTS(0xE070, 24, 24, CURRENT_ART_FONT),
    SENT(0xE100, 24, 24, CURRENT_ART_FONT),
    ALERTS(0xE040, 24, 24, CURRENT_ART_FONT),
    PARTY(0xE090, 24, 24, CURRENT_ART_FONT),
    NAV_SOCIAL(0xE180, 20, 20, CURRENT_ART_FONT),
    NAV_GAMEPLAY(0xE1B0, 20, 20, CURRENT_ART_FONT),
    NAV_GENERAL(0xE160, 20, 20, CURRENT_ART_FONT),
    NAV_REGION(0xE170, 20, 20, CURRENT_ART_FONT),
    CARD_GENERAL(0xE000, 24, 24, CURRENT_ART_FONT),
    CARD_REGION(0xE010, 24, 24, CURRENT_ART_FONT);

    fun component(dy: Int, color: TextColor): Component =
        Component.text((code + dy).toChar()).font(font).color(color).shadowColor(ShadowColor.none())

    companion object {
        fun navigationIcon(icon: DialogIcon): DialogArt =
            when (icon) {
                DialogIcon.LOBBY -> CLOCK
                DialogIcon.GLOBE -> GLOBE
                DialogIcon.GENERAL -> NAV_GENERAL
                DialogIcon.REGION -> NAV_REGION
            }

        fun cardIcon(icon: DialogIcon): DialogArt =
            when (icon) {
                DialogIcon.LOBBY -> CLOCK
                DialogIcon.GLOBE -> GLOBE
                DialogIcon.GENERAL -> CARD_GENERAL
                DialogIcon.REGION -> CARD_REGION
            }
    }
}

/** Paint-only snapshot. No hit strips, callback keys or hover data survive. */
class DialogBackdrop internal constructor(private val paint: (Int) -> Component) {
    // The title shares its row with the client's 30px info control.
    fun title(): Component = paint(CardGrid.WIDTH - 30)

    internal fun beforeInput(): Component = paint((CardGrid.WIDTH - GameDialog.SEARCH_WIDTH) / 2)
}

internal class DialogCanvas(
    height: Int,
    private val interactive: Boolean = true,
    private val lineWidth: Int = CardGrid.WIDTH,
    private val horizontalPadding: Int = 0,
    private val leadingRows: Int = 0,
) {
    private data class Draw(val x: Int, val advance: Int, val component: Component)

    private data class Hit(val rect: Rect, val action: ClickEvent<*>, val hover: Component?)

    private class Line {
        val art = mutableListOf<Draw>()
        val labels = mutableListOf<Draw>()
        val hits = mutableListOf<Hit>()
        val scanlines = mutableListOf<Draw>()
    }

    private val lines = List(height / CardGrid.LINE_HEIGHT) { Line() }

    fun art(sprite: DialogArt, x: Int, y: Int, color: TextColor = NamedTextColor.WHITE) {
        val dy = y % CardGrid.LINE_HEIGHT
        lines[y / CardGrid.LINE_HEIGHT].art +=
            Draw(x, sprite.width + 1, sprite.component(dy, color))
    }

    /** Three fixed advances. The pack animates their brightness locally, without another packet. */
    fun queueDots(x: Int, y: Int, font: Key = Key.key("grounds", "menu/outline")) {
        require(y % CardGrid.LINE_HEIGHT == 0)
        repeat(3) { i ->
            val dot =
                Component.text((0xE008 + i).toChar())
                    .font(font)
                    .color(NamedTextColor.WHITE)
                    .shadowColor(ShadowColor.none())
            lines[y / CardGrid.LINE_HEIGHT].art += Draw(x + 6 * i, 4, dot)
        }
    }

    fun compass(code: Int, x: Int, y: Int, width: Int, tint: TextColor = NamedTextColor.WHITE) {
        require(y % CardGrid.LINE_HEIGHT == 0)
        val component =
            Component.text(code.toChar())
                .font(Key.key("grounds", "menu/compass"))
                .color(tint)
                .shadowColor(ShadowColor.none())
        lines[y / CardGrid.LINE_HEIGHT].art += Draw(x, width + 1, component)
    }

    /** Keep the native 8px advance. SidebarHeadShader expands these marked tints. */
    fun head(
        head: PlayerHeadObjectContents,
        centerX: Int,
        top: Int,
        button: Boolean,
        portrait: Boolean = false,
    ) {
        require(top % CardGrid.LINE_HEIGHT == 0)
        val glyph =
            Component.`object`(head)
                .color(
                    TextColor.color(if (portrait) 0xfefdfc else if (button) 0xfefdfa else 0xfefdfb)
                )
                .shadowColor(ShadowColor.none())
        lines[top / CardGrid.LINE_HEIGHT + 1].art += Draw(centerX - 4, 8, glyph)
    }

    fun hub(index: Int, x: Int, y: Int, width: Int) {
        require(y % 9 == 0)
        val sprite =
            Component.text((0xE000 + index).toChar())
                .font(Key.key("grounds", "menu/hub"))
                .color(NamedTextColor.WHITE)
                .shadowColor(ShadowColor.none())
        lines[y / 9].art += Draw(x, width + 1, sprite)
    }

    fun landscape(
        index: Int,
        rect: Rect,
        selected: Boolean,
        tint: TextColor = NamedTextColor.WHITE,
    ) {
        val wide = rect.width == 372
        require(rect.y % CardGrid.LINE_HEIGHT == 0 && rect.height == CardGrid.ROW_HEIGHT)
        require(wide || rect.width == 183)
        val palette = Math.floorMod(index, 8)
        val base = if (wide) 16 + palette * 2 else palette + if (selected) 8 else 0
        val width = if (wide) 186 else 183
        repeat(if (wide) 2 else 1) { half ->
            val image =
                Component.text((0xE000 + base + half).toChar())
                    .font(Key.key("grounds", "menu/hub"))
                    .color(tint)
                    .shadowColor(ShadowColor.none())
            lines[rect.y / CardGrid.LINE_HEIGHT].art +=
                Draw(rect.x + width * half, width + 1, image)
        }
    }

    fun tile(rect: Rect, tile: DialogArt, edge: DialogArt) {
        for (y in rect.y until rect.bottom step tile.height) {
            var x = rect.x
            while (x + tile.width <= rect.right) {
                art(tile, x, y)
                x += tile.width
            }
            while (x < rect.right) {
                art(edge, x, y)
                x++
            }
        }
    }

    fun label(
        value: String,
        rect: Rect,
        font: DialogFont,
        color: TextColor = NamedTextColor.WHITE,
        bold: Boolean = false,
        centered: Boolean = true,
        shadow: Boolean = false,
        fixedBaseline: Boolean = false,
    ) {
        val text = font.fit(value, rect.width, bold)
        if (text.runs.isEmpty()) return
        val x = if (centered) rect.centredX(text.ink.width) - text.ink.x else rect.x - text.ink.x
        // Shared baselines must not move when a translation contains descenders.
        val y =
            if (fixedBaseline) rect.y else rect.y + (rect.height - text.ink.height) / 2 - text.ink.y
        val dy = y % CardGrid.LINE_HEIGHT
        var cursor = x
        for ((content, vanilla, advance) in text.runs) {
            val run =
                Component.text(content)
                    .font(font.key(dy, vanilla))
                    .color(color)
                    .shadowColor(if (shadow) CAPTION_SHADOW else ShadowColor.none())
                    .decoration(TextDecoration.BOLD, bold)
            lines[y / CardGrid.LINE_HEIGHT].labels += Draw(cursor, advance, run)
            cursor += advance
        }
    }

    /**
     * Double-size Vanilla ASCII for short featured names. Keep the measured font for other scripts.
     */
    fun hubTitle(
        value: String,
        rect: Rect,
        color: TextColor,
        centered: Boolean = true,
        shadow: Boolean = false,
    ) {
        // Compass uses Vanilla ASCII at double scale. Keep localized glyphs in the Settings font.
        val words = value.split(' ')
        val widths =
            words.map { word ->
                DialogFont.HINT.fit(word, 384, false).runs.sumOf { it.advance } * 2 - word.length
            }
        val width = widths.sum() + (words.size - 1) * 8
        if (
            width > rect.width ||
                words.any { it.isEmpty() } ||
                value.any { it !in ' '..'~' && it != '·' }
        ) {
            label(
                value,
                rect,
                DialogFont.HEADER,
                color,
                bold = true,
                centered = centered,
                shadow = shadow,
            )
            return
        }
        var x = if (centered) rect.centredX(width) else rect.x
        val row = (rect.y + (rect.height - 14) / 2 + 4) / 9
        words.forEachIndexed { index, word ->
            val advance = widths[index]
            if (word == "·")
                label(word, Rect(x, row * 9, 4, 14), DialogFont.LABEL, color, shadow = shadow)
            else {
                val text =
                    Component.text(word)
                        .font(Key.key("grounds", "menu/compass_title"))
                        .color(color)
                        .shadowColor(if (shadow) CAPTION_SHADOW else ShadowColor.none())
                lines[row].labels += Draw(x, advance, text)
            }
            x += advance + 8
        }
    }

    fun featuredTitle(value: String, x: Int, y: Int, width: Int): Boolean {
        if (value.isEmpty() || value.any { it !in 'A'..'Z' && it !in 'a'..'z' }) return false
        val advance = DialogFont.HINT.fit(value, 384, false).runs.sumOf { it.advance } * 2
        if (advance > width || y % 9 != 0) return false
        val text =
            Component.text(value)
                .font(Key.key("grounds", "menu/compass_title"))
                .color(NamedTextColor.WHITE)
                .shadowColor(CAPTION_SHADOW)
                .decorate(TextDecoration.BOLD)
        lines[y / 9].labels += Draw(x, advance, text)
        return true
    }

    fun titleBar(title: String, navigation: DialogNavigation?, width: Int = 383) {
        val inset = if (navigation == null) 9 else 38
        label(title, Rect(inset, 3, width - inset * 2, 32), DialogFont.HEADER)
        if (navigation == null) return
        fun button(x: Int, control: DialogControl) {
            val rect = Rect(x, 9, 18, 18)
            val marker =
                GameDialog.outline(rect, lines.size * 9, control.label, "", panelWidth = width)
            // Navigation stays active even while the rest of the screen is loading.
            for (dy in 0 until rect.height) {
                val y = rect.y + dy
                val tooltip =
                    Component.text()
                        .append(marker.content(GameDialog.outlineRows[dy]))
                        .append(Component.text(control.label))
                        .build()
                val hit =
                    Component.text((0xe000 + y % 9).toChar())
                        .font(Key.key("grounds", "menu/nav_hit"))
                        .shadowColor(ShadowColor.none())
                        .clickEvent(requireNotNull(control.action))
                        .hoverEvent(HoverEvent.showText(tooltip))
                lines[y / 9 - 1].scanlines += Draw(x, rect.width, hit)
            }
        }
        navigation.back?.let {
            hub(96, 12, 9, 18)
            button(12, it)
        }
        art(DialogArt.CLOSE, width - 30, 9)
        button(width - 30, navigation.close)
    }

    fun hit(rect: Rect, action: ClickEvent<*>?, hover: Component? = null) {
        if (!interactive || action == null) return
        check(rect.y % CardGrid.LINE_HEIGHT == 0 && rect.height % CardGrid.LINE_HEIGHT == 0)
        val hit = Hit(rect, action, hover)
        for (row in rect.y / CardGrid.LINE_HEIGHT until rect.bottom / CardGrid.LINE_HEIGHT) {
            lines[row].hits += hit
        }
    }

    /**
     * A transparent tooltip style lets the client draw the five control quads only on hover. Each
     * hit carries the cursor row, including when a label extends beyond its tab icon. Keep the
     * width and face tables in sync with ControlHover in the platform pack.
     */
    fun controlHit(target: Rect, action: ClickEvent<*>?) = controlHit(target, target, action)

    fun controlHit(
        target: Rect,
        face: Rect,
        action: ClickEvent<*>?,
        tooltip: ((Int) -> Component)? = null,
    ) {
        if (!interactive || action == null) return
        val widths = listOf(36, 78, 80, 94, 96, 108, 144, 28, 100, 183, 186)
        val index = widths.indexOf(if (target.width == 372) 186 else target.width)
        val shape =
            when (face.width) {
                100 -> 6
                183 ->
                    when (face.height) {
                        18 -> 7
                        36 -> 8
                        45 -> 9
                        else -> error("Unsupported panel height")
                    }
                372 -> 10
                else -> listOf(28, 36, 78, 80, 96, 144).indexOf(face.width)
            }
        require(
            index >= 0 &&
                shape >= 0 &&
                target.y >= 9 &&
                target.y % 9 % 2 == 0 &&
                (target.bottom % 9 % 2 == 0 ||
                    (target.y % 9 == 0 && face.width == 28 && target.height == 28))
        )
        // The shader positions the face relative to the full scrollable body.
        val bodyY = face.y + leadingRows * CardGrid.LINE_HEIGHT
        val bodyRows = lines.size + leadingRows
        require(face.x in 0..511 && bodyY in 0..511 && bodyRows < 64)
        val payload = TextColor.color((face.x shl 15) or (bodyY shl 6) or bodyRows)
        val font = Key.key("grounds", "menu/control_hit")
        for (dy in 0 until target.height) {
            // Strips are aligned to the canvas, including faces that begin mid-line.
            val offset =
                if (dy == 27 && target.height == 28 && target.y % 9 == 0) 9 else (target.y + dy) % 9
            if (offset < 9 && offset % 2 != 0) continue
            val row = target.y + dy - face.y + 8
            require(row in 0..63)
            val group = shape * 128 + row * 2 + if (offset >= 8) 1 else 0
            val hover =
                if (tooltip != null) HoverEvent.showText(tooltip(dy))
                else {
                    val marker =
                        Component.text(String(CharArray(5) { (0xE000 + group * 5 + it).toChar() }))
                            .font(Key.key("grounds", "menu/control_hover"))
                            .color(payload)
                            .shadowColor(ShadowColor.none())
                    HoverEvent.showItem(
                        Key.key("minecraft", "paper"),
                        1,
                        mapOf(
                            Key.key("minecraft", "item_name") to dataComponentValue(marker),
                            Key.key("minecraft", "tooltip_style") to
                                dataComponentValue("grounds:control"),
                        ),
                    )
                }
            val hit =
                Component.text(
                        (0xE000 + index * 16 + offset)
                            .toChar()
                            .toString()
                            .repeat(if (target.width == 372) 2 else 1)
                    )
                    .font(font)
                    .shadowColor(ShadowColor.none())
                    .clickEvent(action)
                    .hoverEvent(hover)
            lines[(target.y + dy) / 9 - 1].scanlines += Draw(target.x, target.width, hit)
        }
    }

    /**
     * Cover each text line with four two-pixel hit areas and one last pixel. A tooltip per pixel
     * exceeds the vanilla NBT budget on a full page. Drawing from the previous line permits
     * negative ascents, with the bitmap top at baseline (7) minus ascent.
     */
    fun outlineHits(rect: Rect, action: ClickEvent<*>?, tooltip: (Int) -> Component) {
        if (!interactive || action == null) return
        require(rect.width == 183 || rect.width == 372)
        val wide = rect.width == 372
        val font = Key.key("grounds", "menu/outline_hit")
        for (row in 0 until rect.height) {
            if (row % 9 % 2 != 0) continue
            val y = rect.y + row
            val code = (if (wide) 0xE010 else 0xE000) + y % 9
            val hit =
                Component.text(code.toChar().toString().repeat(if (wide) 2 else 1))
                    .font(font)
                    .shadowColor(ShadowColor.none())
                    .clickEvent(action)
                    .hoverEvent(HoverEvent.showText(tooltip(row)))
            lines[y / 9 - 1].scanlines += Draw(rect.x, rect.width, hit)
        }
    }

    fun backdrop(): DialogBackdrop? {
        // Never reference a missing font variant if a future view grows taller.
        if (lines.size > 48) return null
        return DialogBackdrop { advance -> paintBackdrop(advance) }
    }

    private fun paintBackdrop(advanceTo: Int): Component {
        val body = Component.text()
        var cursor = 0
        for ((i, line) in lines.withIndex()) {
            for ((x, advance, part) in line.art + line.labels) {
                val key = part.font() ?: continue
                if (key.namespace() != "grounds") continue
                val color = part.color() ?: NamedTextColor.WHITE
                body.move(x - cursor)
                // Use a single middle baseline per text row for the dimmed background.
                val font = key.value()
                val variant =
                    if (font.startsWith("menu/concept_")) {
                        font.dropLast(1) + "4"
                    } else font
                body.append(
                    part
                        .font(Key.key("grounds", "popup/$i/$variant"))
                        .color(
                            TextColor.color(
                                color.red() * 3 / 5,
                                color.green() * 3 / 5,
                                color.blue() * 3 / 5,
                            )
                        )
                )
                cursor = x + advance
            }
        }
        body.move(advanceTo - cursor)
        return body.build()
    }

    fun render(): Component {
        val body = Component.text()
        repeat(leadingRows) { body.append(Component.newline()) }
        for ((index, line) in lines.withIndex()) {
            if (index > 0) body.append(Component.newline())
            var cursor = -horizontalPadding

            // Minecraft tests each line's invisible 9px bitmap strips from left to right.
            // Art and labels carry no events, so the pixels they paint cannot claim another hit.
            for ((rect, action, hover) in line.hits.sortedBy { it.rect.x }) {
                check(rect.x >= cursor) { "Dialog hit areas must not overlap" }
                body.move(rect.x - cursor)
                for (bit in 0..8) {
                    if (rect.width and (1 shl bit) == 0) continue
                    body.append(
                        Component.text((0xE070 + bit * 16).toChar())
                            .font(ART_FONT)
                            .color(NamedTextColor.WHITE)
                            .shadowColor(ShadowColor.none())
                            .clickEvent(action)
                            .hoverEvent(hover?.let { HoverEvent.showText(it) })
                    )
                    body.move(-1)
                }
                cursor = rect.right
            }

            // Reset the cursor and give every painted line the same net advance for centering.
            body.move(lineWidth + horizontalPadding - cursor)
            body.move(-(lineWidth + 2 * horizontalPadding))
            cursor = -horizontalPadding
            for ((x, advance, component) in line.scanlines + line.art + line.labels) {
                body.move(x - cursor)
                body.append(component)
                cursor = x + advance
            }
            body.move(lineWidth + horizontalPadding - cursor)
        }
        return body.build()
    }

    private fun net.kyori.adventure.text.TextComponent.Builder.move(pixels: Int) {
        if (pixels == 0) return
        val distance = kotlin.math.abs(pixels)
        val start = if (pixels < 0) 0xF800 else 0xF820
        val spaces = buildString {
            for (bit in 0..8) {
                if (distance and (1 shl bit) != 0) append((start + bit).toChar())
            }
        }
        append(Component.text(spaces).font(Key.key("grounds", "menu/space")))
    }
}
