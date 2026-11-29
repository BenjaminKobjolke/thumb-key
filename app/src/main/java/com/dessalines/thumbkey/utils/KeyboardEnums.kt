package com.dessalines.thumbkey.utils

// Keyboard modes, settings, and navigation enums.

import androidx.annotation.StringRes
import com.dessalines.thumbkey.R

enum class CursorAccelerationMode(
    @param:StringRes val resId: Int,
) {
    LINEAR(R.string.slide_cursor_acceleration_linear),
    QUADRATIC(R.string.slide_cursor_acceleration_quadratic),
    THRESHOLD(R.string.slide_cursor_acceleration_threshold_acceleration),
    CONSTANT(R.string.slide_cursor_acceleration_constant),
}

enum class KeyboardMode {
    MAIN,
    SHIFTED,
    NUMERIC,
    EMOJI,
    CTRLED,
    ALTED,
    CLIPBOARD,
    TRANSCRIPTS,
    SKETCH,
}

enum class SwipeDirection {
    LEFT,
    TOP_LEFT,
    TOP,
    TOP_RIGHT,
    RIGHT,
    BOTTOM_RIGHT,
    BOTTOM,
    BOTTOM_LEFT,
}

enum class ColorVariant {
    PRIMARY,
    SECONDARY,
    SURFACE,
    SURFACE_VARIANT,
    MUTED,
}

enum class FontSizeVariant {
    LARGE,
    MEDIUM,
    SMALL,
    SMALLEST,
}

enum class ThemeMode(
    @param:StringRes val resId: Int,
) {
    System(R.string.system),
    Light(R.string.light),
    Dark(R.string.dark),
}

enum class ThemeColor(
    @param:StringRes val resId: Int,
) {
    Dynamic(R.string.dynamic),
    Green(R.string.green),
    Pink(R.string.pink),
    Srcery(R.string.srcery),
    Blue(R.string.blue),
    Dracula(R.string.dracula),
    Twilight(R.string.twilight),
    HighContrast(R.string.high_contrast),
    HighContrastColorful(R.string.high_contrast_colorful),
    Ancom(R.string.ancom),
    Matrix(R.string.matrix),
    Neon(R.string.neon),
    Magma(R.string.magma),
}

enum class KeyboardPosition(
    @param:StringRes val resId: Int,
) {
    Center(R.string.center),
    Right(R.string.right),
    Left(R.string.left),
    Dual(R.string.dual),
    Floating(R.string.floating),
    ;

    companion object {
        fun fromStoredValue(value: Int): KeyboardPosition = entries.getOrElse(value) { Center }
    }
}

enum class FloatingHandlePosition(
    @param:StringRes val resId: Int,
) {
    Bottom(R.string.bottom),
    Top(R.string.top),
}

enum class KeyAnimationType(
    @param:StringRes val resId: Int,
) {
    SlideFromTop(R.string.key_animation_slide_from_top),
    SlideFromBottom(R.string.key_animation_slide_from_bottom),
    SlideFromLeft(R.string.key_animation_slide_from_left),
    SlideFromRight(R.string.key_animation_slide_from_right),
    Fade(R.string.key_animation_fade),
    FromOrigin(R.string.key_animation_from_origin),
}

enum class SwipeNWay {
    EIGHT_WAY,
    FOUR_WAY_CROSS,
    FOUR_WAY_DIAGONAL,
    TWO_WAY_VERTICAL,
    TWO_WAY_HORIZONTAL,
}

enum class SlideType {
    NONE,
    MOVE_CURSOR,
    DELETE,
}

data class Selection(
    var start: Int,
    var end: Int,
    var active: Boolean,
    val maxLength: Int = Int.MAX_VALUE,
) {
    constructor() : this(0, 0, false, 0)

    val selectionStart: Int
        get() = minOf(start, end).coerceIn(0, maxLength.coerceAtLeast(0))

    val selectionEnd: Int
        get() = maxOf(start, end).coerceIn(0, maxLength.coerceAtLeast(0))

    fun left() {
        left(1)
    }

    fun left(index: Int) {
        end = (end - index).coerceIn(0, maxLength.coerceAtLeast(0))
    }

    fun right() {
        right(1)
    }

    fun right(index: Int) {
        end = (end + index).coerceIn(0, maxLength.coerceAtLeast(0))
    }
}

enum class ImeSwitchMode(
    @param:StringRes val resId: Int,
) {
    Picker(R.string.ime_switch_mode_picker),
    Previous(R.string.ime_switch_mode_previous),
    Next(R.string.ime_switch_mode_next),
}

enum class CircularDirection {
    Clockwise,
    Counterclockwise,
}

enum class CircularDragAction(
    @param:StringRes val resId: Int,
) {
    OppositeCase(R.string.send_oppsite_case),
    Numeric(R.string.send_numeric),
}
