package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.HomeScreen

val renderScreens: List<RenderScreen> =
    listOf(
        RenderScreen(
            name = "home",
            states = mapOf("connected" to @Composable { home: Home -> HomeScreen(homeName = home.name) }),
        ),
    )
