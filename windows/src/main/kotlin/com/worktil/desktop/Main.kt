package com.worktil.desktop

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    val state = rememberWindowState(
        size = DpSize(1180.dp, 780.dp),
        position = WindowPosition.Aligned(androidx.compose.ui.Alignment.Center)
    )
    Window(
        onCloseRequest = ::exitApplication,
        title = "WorkTil — Document Utility",
        icon = painterResource("worktil_icon.png"),
        state = state
    ) {
        WorkTilDesktopApp()
    }
}
