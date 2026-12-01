package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.counted
import java.time.Instant

/** A room transition finished opening [room]: one use of the room (layout §8.6). */
fun App.countUse(room: RoomId) {
    reduce { it.copy(use = it.use.counted(listOf(LayoutKey.Room(room)), Instant.now())) }
}
