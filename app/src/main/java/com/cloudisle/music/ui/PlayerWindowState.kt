package com.cloudisle.music.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 全屏沉浸式时让根布局暂时不吃系统栏 inset，避免黑边。 */
object PlayerWindowState {
    var immersive by mutableStateOf(false)
}
