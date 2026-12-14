package top.schlen.terminal.terminal

enum class TerminalKey {
    ESC, TAB, CTRL, ALT, ARROW_UP, ARROW_DOWN, ARROW_LEFT, ARROW_RIGHT,
    HOME, END, PAGE_UP, PAGE_DOWN, F1, F2, F3, F4, F5, F6,
    F7, F8, F9, F10, F11, F12,
}

data class TerminalKeyEvent(val key: TerminalKey, val pressed: Boolean)
