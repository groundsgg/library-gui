package gg.grounds.gui.dialog

import gg.grounds.gui.layout.Rect
import java.text.Normalizer
import net.kyori.adventure.key.Key

/** Text widths and ink boxes are pinned to the bitmap glyphs used by the Settings pack. */
internal enum class DialogFont(private val role: String) {
    HEADER("header"),
    LABEL("label"),
    HINT("hint");

    data class Text(val runs: List<Run>, val ink: Rect)

    data class Run(val content: String, val vanilla: Boolean, val advance: Int)

    private data class Glyph(val advance: Int, val ink: Rect, val vanilla: Boolean = false) {
        fun advance(bold: Boolean) = advance + if (bold) 1 else 0
    }

    private val metrics by lazy {
        checkNotNull(DialogFont::class.java.getResourceAsStream("role-$role-metrics.txt"))
            .bufferedReader()
            .useLines { lines ->
                lines
                    .filter { it.isNotBlank() && !it.startsWith("#") }
                    .associate { line ->
                        val fields = line.split(' ')
                        fields[0].toInt(16) to
                            Glyph(
                                fields[1].toInt(),
                                Rect(
                                    fields[2].toInt(),
                                    fields[3].toInt(),
                                    fields[4].toInt(),
                                    fields[5].toInt(),
                                ),
                            )
                    }
            }
    }

    private val fonts =
        List(CardGrid.LINE_HEIGHT) { dy -> Key.key("grounds", "menu/concept_${role}_$dy") }

    fun key(dy: Int, vanilla: Boolean): Key =
        if (vanilla) Key.key("minecraft", "default") else fonts[dy]

    fun fit(value: String, width: Int, bold: Boolean): Text {
        val normalized = Normalizer.normalize(value, Normalizer.Form.NFC).trim()
        val glyphs =
            normalized.codePoints().toArray().map { codePoint ->
                when {
                    // Vanilla punctuation ignores our per-line vertical offset.
                    codePoint == '’'.code -> '\''.code
                    codePoint in metrics || codePoint in PUNCTUATION -> codePoint
                    Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint) ->
                        ' '.code
                    else -> '?'.code
                }
            }
        if (glyphs.sumOf { glyph(it).advance(bold) } <= width) return measure(glyphs, bold)

        val ellipsis = '…'.code
        var left = width - glyph(ellipsis).advance(bold)
        if (left < 0) return Text(emptyList(), Rect(0, 0, 0, 0))
        val kept =
            glyphs.takeWhile { codePoint ->
                left -= glyph(codePoint).advance(bold)
                left >= 0
            }
        return measure(kept.dropLastWhile { it == ' '.code } + ellipsis, bold)
    }

    private fun glyph(codePoint: Int): Glyph = metrics[codePoint] ?: PUNCTUATION.getValue(codePoint)

    private fun measure(codePoints: List<Int>, bold: Boolean): Text {
        var cursor = 0
        var ink: Rect? = null
        val runs = mutableListOf<Run>()
        for ((vanilla, segment) in codePoints.splitByFont()) {
            val start = cursor
            val content = buildString {
                for (cp in segment) {
                    val glyph = glyph(cp)
                    val box = glyph.ink
                    if (box.width > 0) {
                        val drawn =
                            Rect(cursor + box.x, box.y, box.width + if (bold) 1 else 0, box.height)
                        ink =
                            ink?.let { bounds ->
                                val left = minOf(bounds.x, drawn.x)
                                val top = minOf(bounds.y, drawn.y)
                                Rect(
                                    left,
                                    top,
                                    maxOf(bounds.right, drawn.right) - left,
                                    maxOf(bounds.bottom, drawn.bottom) - top,
                                )
                            } ?: drawn
                    }
                    cursor += glyph.advance(bold)
                    appendCodePoint(cp)
                }
            }
            runs += Run(content, vanilla, cursor - start)
        }
        return Text(runs, ink ?: Rect(0, 0, 0, 0))
    }

    private fun List<Int>.splitByFont(): List<Pair<Boolean, List<Int>>> {
        val segments = mutableListOf<Pair<Boolean, MutableList<Int>>>()
        for (codePoint in this) {
            val vanilla = glyph(codePoint).vanilla
            if (segments.lastOrNull()?.first != vanilla) segments += vanilla to mutableListOf()
            segments.last().second += codePoint
        }
        return segments
    }

    companion object {
        // These punctuation glyphs are in Vanilla 26.3's nonlatin_european bitmap but outside
        // the roles' Latin ranges. Their native advances keep the body line centered.
        private val PUNCTUATION =
            mapOf(
                '–'.code to Glyph(7, Rect(0, 3, 6, 1), vanilla = true),
                '—'.code to Glyph(9, Rect(0, 3, 8, 1), vanilla = true),
                '…'.code to Glyph(8, Rect(0, 6, 7, 1), vanilla = true),
            )
    }
}
