package app.murmur.launcher.ui.theme

/**
 * Raw ARGB design tokens for the "Signal" direction.
 *
 * Plain Long constants (no Compose types) so JVM unit tests can check them
 * (see PaletteContrastTest). Do not add a colour here without adding it to
 * that test if it is ever used for text.
 */
object Palette {
    const val Ink = 0xFF0A0B0AL      // app background
    const val Surface = 0xFF111411L  // cards, search pill
    const val Raised = 0xFF181C19L   // tiles, icon wells
    const val Line = 0xFF232A25L     // hairlines, ripple rings (decorative only)
    const val Text = 0xFFE6EDE8L
    const val Muted = 0xFF8E9A93L
    const val Signal = 0xFF7CF0C0L   // the one accent
    const val Pearl = 0xFFEFE7D6L    // reserved for Pro. Never use it elsewhere.
}
