package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.ConfigJson

internal fun ConfigJson.toHome(): Home = Home(name = locationName)
