package com.dayarc.journal.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Minimal original line-style icons (24dp grid), filled silhouettes for reliability. */
private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(block).build()

private fun ImageVector.Builder.p(d: String) {
    // SVG path parser: absolute + relative M/L/H/V/C/Q/A/Z with implicit repeats.
    // (The previous version only recognised uppercase commands while every icon
    // below uses lowercase relative ones, so it threw NumberFormatException on
    // first composition and crashed the app on open.)
    path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) {
        val tokens = Regex("[MLHVCQAZmlhvcqaz]|-?\\d*\\.?\\d+").findAll(d).map { it.value }.toList()
        var i = 0; var cmd = 'M'
        var cx = 0f; var cy = 0f; var startX = 0f; var startY = 0f
        fun n(): Float = tokens[i++].toFloat()
        fun isCmd(t: String) = t.length == 1 && t[0].isLetter()
        while (i < tokens.size) {
            if (isCmd(tokens[i])) { cmd = tokens[i][0]; i++ }
            val rel = cmd.isLowerCase()
            when (cmd.uppercaseChar()) {
                'M' -> {
                    val x = n(); val y = n()
                    cx = if (rel) cx + x else x; cy = if (rel) cy + y else y
                    moveTo(cx, cy); startX = cx; startY = cy
                    cmd = if (rel) 'l' else 'L'
                }
                'L' -> { val x = n(); val y = n(); cx = if (rel) cx + x else x; cy = if (rel) cy + y else y; lineTo(cx, cy) }
                'H' -> { val x = n(); cx = if (rel) cx + x else x; lineTo(cx, cy) }
                'V' -> { val y = n(); cy = if (rel) cy + y else y; lineTo(cx, cy) }
                'C' -> {
                    var x1 = n(); var y1 = n(); var x2 = n(); var y2 = n(); var x = n(); var y = n()
                    if (rel) { x1 += cx; y1 += cy; x2 += cx; y2 += cy; x += cx; y += cy }
                    curveTo(x1, y1, x2, y2, x, y); cx = x; cy = y
                }
                'Q' -> {
                    var x1 = n(); var y1 = n(); var x = n(); var y = n()
                    if (rel) { x1 += cx; y1 += cy; x += cx; y += cy }
                    quadTo(x1, y1, x, y); cx = x; cy = y
                }
                'A' -> {
                    val rx = n(); val ry = n(); n(); val la = n() != 0f; val sw = n() != 0f
                    var x = n(); var y = n(); if (rel) { x += cx; y += cy }
                    arcTo(rx, ry, 0f, la, sw, x, y); cx = x; cy = y
                }
                'Z' -> { close(); cx = startX; cy = startY }
            }
        }
    }
}

object DayarcIcons {
    val Calendar = icon("calendar") { p("M5 3h2v2h10V3h2v2h3v16H2V5h3V3zM4 9v10h16V9H4z") }
    val Book = icon("book") { p("M12 5C10 3.5 7 3 4 3v16c3 0 6 .5 8 2 2-1.5 5-2 8-2V3c-3 0-6 .5-8 2zM12 7v12") }
    val History = icon("history") { p("M12 4a8 8 0 1 1-7.4 5H2l3.5-3.5L9 9H6.6A6 6 0 1 0 12 6v3l4 2-1 1.7-5-2.7V6z") }
    val Quote = icon("quote") { p("M4 15c0-4 2-7 6-8l1 2c-2 .7-3 2-3.2 4H11v7H4v-5zM13 15c0-4 2-7 6-8l1 2c-2 .7-3 2-3.2 4H20v7h-7v-5z") }
    val Settings = icon("settings") { p("M10.5 2h3l.6 3.2 2.8-1.6 2.1 2.1-1.6 2.8L20.6 9v3l-3.2.6 1.6 2.8-2.1 2.1-2.8-1.6L13.5 19h-3l-.6-3.3-2.8 1.6-2.1-2.1 1.6-2.8L3.4 12V9l3.2-.6L5 5.6l2.1-2.1 2.8 1.7L10.5 2zM12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z") }
    val Mic = icon("mic") { p("M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3zM5 11h2a5 5 0 0 0 10 0h2a7 7 0 0 1-6 6.9V21h-2v-3.1A7 7 0 0 1 5 11z") }
    val Share = icon("share") { p("M18 3a3 3 0 0 1 1.8 5.4L9.4 14.6a3 3 0 0 1 0 1.8l10.4 6.2A3 3 0 1 1 18 25.4a3 3 0 0 1-2.4-1.2L5.2 18a3 3 0 1 1 0-4L15.6 7.8A3 3 0 0 1 18 3z") }
    val Heart = icon("heart") { p("M12 21C7 16.5 3 13.3 3 9.3A4.8 4.8 0 0 1 12 6a4.8 4.8 0 0 1 9 3.3c0 4-4 7.2-9 11.7z") }
    val HeartOutline = icon("heart_o") { p("M12 21C7 16.5 3 13.3 3 9.3A4.8 4.8 0 0 1 12 6a4.8 4.8 0 0 1 9 3.3c0 4-4 7.2-9 11.7zM12 18.6c3.9-3.5 7-6.1 7-9.3A3 3 0 0 0 12 8.2 3 3 0 0 0 5 9.3c0 3.2 3.1 5.8 7 9.3z") }
    val Wind = icon("wind") { p("M3 8h10a3 3 0 1 0-3-3l-1.4 1.4A5 5 0 1 1 13 10H3V8zM2 12h15a3 3 0 1 1-3 3l-1.4-1.4A5 5 0 1 0 17 14H2v-2zM3 16h7v2H3v-2z") }
    val Edit = icon("edit") { p("M3 17.2V21h3.8L17.9 9.9l-3.8-3.8L3 17.2zM20.7 7.1a1 1 0 0 0 0-1.4l-2.4-2.4a1 1 0 0 0-1.4 0l-1.8 1.8 3.8 3.8 1.8-1.8z") }
    val Search = icon("search") { p("M10 3a7 7 0 1 0 4.4 12.5l5 5 1.6-1.6-5-5A7 7 0 0 0 10 3zm0 2a5 5 0 1 1 0 10 5 5 0 0 1 0-10z") }
    val ArrowRight = icon("arrow") { p("M4 11h12.2l-4.6-4.6L13 5l7 7-7 7-1.4-1.4 4.6-4.6H4v-2z") }
    val ArrowBack = icon("back") { p("M20 11H7.8l4.6-4.6L11 5l-7 7 7 7 1.4-1.4L7.8 13H20v-2z") }
    val Check = icon("check") { p("M9 16.2L4.8 12l-1.4 1.4L9 19 21 7l-1.4-1.4L9 16.2z") }
    val Volume = icon("volume") { p("M4 9v6h4l6 5V4L8 9H4zM16.5 8.5a5 5 0 0 1 0 7l-1.4-1.4a3 3 0 0 0 0-4.2l1.4-1.4z") }
    val Pause = icon("pause") { p("M6 4h4v16H6V4zM14 4h4v16h-4V4z") }
    val Play = icon("play") { p("M7 4l13 8-13 8V4z") }
    val Download = icon("download") { p("M11 3h2v10.2l3.6-3.6L18 11l-6 6-6-6 1.4-1.4L11 13.2V3zM5 19h14v2H5v-2z") }
    val Lock = icon("lock") { p("M12 3a5 5 0 0 1 5 5v3h1v10H6V11h1V8a5 5 0 0 1 5-5zm0 2a3 3 0 0 0-3 3v3h6V8a3 3 0 0 0-3-3z") }
}
