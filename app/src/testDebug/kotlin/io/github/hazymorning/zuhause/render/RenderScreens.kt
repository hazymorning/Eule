package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.HomeScreen

/** Every screen the render harness can show. A new screen or state is a new entry here. */
val renderScreens: List<RenderScreen> =
    listOf(
        RenderScreen(
            name = "home",
            states = mapOf("connected" to @Composable { home: Home -> HomeScreen(homeName = home.name) }),
        ),
    )
