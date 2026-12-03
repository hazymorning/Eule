package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

/** A room picture for everyone in the home: into the server's image store, named by the area, taken away with null. */
class RoomPictureTest {
    private val server = FakeServer()
    private val job = SupervisorJob()

    @Suppress("InjectDispatcher") // The threads App's scope gives the client.
    private val client = machineClient(CoroutineScope(job + Dispatchers.Default))

    @After
    fun close() {
        runBlocking { job.cancelAndJoin() }
        server.close()
    }

    @Test
    fun `an administrator's picture is uploaded, named by the area as Home Assistant names it, and taken away again`() =
        connected {
            assertEquals(true, client.canChangeRooms())
            val stored = checkNotNull(client.storePicture(byteArrayOf(1, 2, 3)))
            assertEquals("/api/image/serve/$UPLOADED/original", stored.image)
            val upload = server.uploads.single()
            assertTrue(upload, "name=\"file\"; filename=\"room.jpg\"" in upload && "image/jpeg" in upload)
            assertTrue(client.setRoomPicture(ROOM, stored))
            assertEquals(
                "/api/image/serve/$UPLOADED/512x512",
                server.areaUpdates.single().getValue("picture").jsonPrimitive.content,
            )
            assertTrue(client.setRoomPicture(ROOM, picture = null))
            assertEquals(JsonNull, server.areaUpdates.last()["picture"])
        }

    @Test
    fun `a user who is no administrator changes no room`() =
        connected {
            server.isAdmin = false
            assertEquals(false, client.canChangeRooms())
            val stored = checkNotNull(client.storePicture(byteArrayOf(1, 2, 3)))
            assertFalse(client.setRoomPicture(ROOM, stored))
            assertTrue(server.areaUpdates.isEmpty())
        }

    private fun connected(block: suspend () -> Unit) =
        runBlocking {
            client.restore(signIn(server.home, accessToken = FRESH), emptyList())
            withTimeout(TIMEOUT) {
                client.connection.first { it == Connection.Connected }
                block()
            }
        }
}

private val ROOM = RoomId("living_room")
private val TIMEOUT = 15.seconds
