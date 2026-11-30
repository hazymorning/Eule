package proto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.ui.NavDisplay

data object HomeKey

data class RoomKey(val roomId: String)

class ProtoRoom(val id: String, val name: String, hue: Float, val lights: Int) {
    val image: ImageBitmap = roomImage(hue)
    val tone = Color.hsv(hue, 0.18f, 0.22f)
    val surface = Color.hsv(hue, 0.10f, 0.30f)
}

val rooms = listOf(
    ProtoRoom("kitchen", "Kitchen", 28f, 2),
    ProtoRoom("living", "Living room", 200f, 3),
    ProtoRoom("bedroom", "Bedroom", 280f, 0),
)

private val HomeSurface = Color(0xFFEDE8E1)
private val HomeText = Color(0xFF2B2722)
private val OnImage = Color(0xFFFFFFFF)
val CardRadius = 28.dp

lateinit var lastTransitions: RoomTransitions

private fun roomImage(hue: Float): ImageBitmap {
    val bitmap = Bitmap.createBitmap(600, 800, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val top = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.35f, 0.95f))
    val bottom = android.graphics.Color.HSVToColor(floatArrayOf((hue + 30f) % 360f, 0.55f, 0.35f))
    paint.shader = LinearGradient(0f, 0f, 0f, 800f, top, bottom, Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, 600f, 800f, paint)
    paint.shader = null
    paint.color = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.15f, 1f))
    canvas.drawCircle(420f, 230f, 70f, paint)
    paint.color = android.graphics.Color.HSVToColor(floatArrayOf((hue + 180f) % 360f, 0.30f, 0.25f))
    canvas.drawRect(0f, 560f, 600f, 800f, paint)
    paint.color = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.25f, 0.55f))
    canvas.drawRect(90f, 430f, 330f, 580f, paint)
    return bitmap.asImageBitmap()
}

fun SnapshotStateList<Any>.openRoom(roomId: String) {
    if (lastOrNull() is RoomKey && lastOrNull() != RoomKey(roomId)) removeAt(lastIndex)
    if (lastOrNull() != RoomKey(roomId)) add(RoomKey(roomId))
}

@Composable
fun ProtoApp(backStack: SnapshotStateList<Any>) {
    val scope = rememberCoroutineScope()
    val transitions = remember { RoomTransitions(scope) }
    lastTransitions = transitions
    val open = remember(backStack) {
        { roomId: String ->
            transitions.open(roomId)
            backStack.openRoom(roomId)
        }
    }
    reopenRequest = open
    // Rooms already on the back stack at the first frame (restored) start open; later ones grow.
    androidx.compose.runtime.LaunchedEffect(Unit) { transitions.restoring = false }
    Box(Modifier.fillMaxSize()) {
        NavDisplay(
            backStack = backStack,
            onBack = { backStack.removeLastOrNull() },
            sceneStrategies = listOf(RoomOverlayStrategy(transitions)),
            entryProvider = entryProvider {
                entry<HomeKey> { HomeScreen(transitions, open) }
                entry<RoomKey>(metadata = { key -> metadata { put(RoomIdKey, key.roomId) } }) { key ->
                    RoomScreen(rooms.first { it.id == key.roomId })
                }
            },
        )
    }
}

private fun Modifier.countMeasures(count: () -> Unit): Modifier =
    layout { measurable, constraints ->
        count()
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

@Composable
fun HomeScreen(transitions: RoomTransitions, onOpen: (String) -> Unit) {
    SideEffect { Counters.homeCompositions++ }
    Box(
        Modifier
            .fillMaxSize()
            .coveredByRoom(transitions)
            .background(HomeSurface)
            .countMeasures { Counters.homeMeasures++ },
    ) {
        Column(Modifier.padding(top = 56.dp)) {
            BasicText("Good evening", Modifier.padding(horizontal = 20.dp), TextStyle(HomeText, 18.sp))
            BasicText(
                "5 lights on · Patio door open",
                Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                TextStyle(HomeText, 15.sp),
            )
            Box(
                Modifier.padding(20.dp).fillMaxWidth().height(180.dp).clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFDCD5CB)),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(rooms, key = { it.id }) { room -> RoomCard(room, transitions, onOpen) }
            }
        }
    }
}

@Composable
private fun RoomCard(room: ProtoRoom, transitions: RoomTransitions, onOpen: (String) -> Unit) {
    Box(
        Modifier
            .size(300.dp, 380.dp)
            .roomCard(room.id, transitions)
            .clip(RoundedCornerShape(CardRadius))
            .testTag("card-${room.id}")
            .clickable { onOpen(room.id) },
    ) {
        Image(room.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        RoomCardForeground(room, Modifier.fillMaxSize())
        BasicText(
            room.name,
            Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 64.dp).roomCardName(room.id, transitions),
            TextStyle(OnImage, 26.sp, FontWeight.SemiBold),
        )
    }
}

/** What the card shows besides its backdrop image and name. */
@Composable
private fun RoomCardForeground(room: ProtoRoom, modifier: Modifier) {
    Box(modifier) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color(0x99000000)),
            ),
        )
        BasicText(
            "${room.lights} lights on · 21°",
            Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 32.dp),
            TextStyle(OnImage, 15.sp),
        )
        Box(
            Modifier.align(Alignment.BottomEnd).padding(16.dp).size(64.dp, 40.dp).clip(RoundedCornerShape(20.dp))
                .background(if (room.lights > 0) Color(0xFFF2B33D) else Color(0x66FFFFFF)),
        )
    }
}

@Composable
fun RoomScreen(room: ProtoRoom) {
    SideEffect { Counters.roomCompositions++ }
    remember { Counters.roomFreshCompositions++ }
    val scope = checkNotNull(LocalRoomTransition.current)
    val state = scope.state
    val density = LocalDensity.current
    val radius = with(density) { CardRadius.toPx() }
    val imageSize = Size(room.image.width.toFloat(), room.image.height.toFloat())
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().roomScrim(state).background(room.tone))
        Box(Modifier.fillMaxSize().roomWindow(state, scope.geometry, radius).roomWindowInput(scope)) {
            // The whole picture at its room scale, not clipped to the screen: the card shows a
            // wider crop of it, and only the window's outline clips.
            Box(
                Modifier.fillMaxSize().roomBackdropImage(state, scope.geometry, imageSize).drawBehind {
                    val s = kotlin.math.max(size.width / imageSize.width, size.height / imageSize.height)
                    val w = imageSize.width * s
                    val h = imageSize.height * s
                    drawImage(
                        room.image,
                        dstOffset = androidx.compose.ui.unit.IntOffset(((size.width - w) / 2).toInt(), ((size.height - h) / 2).toInt()),
                        dstSize = androidx.compose.ui.unit.IntSize(w.toInt(), h.toInt()),
                    )
                },
            )
            Box(
                Modifier.fillMaxSize().roomTone(state).background(
                    Brush.verticalGradient(0.22f to Color.Transparent, 0.42f to room.surface.copy(alpha = 0.92f)),
                ),
            )
            RoomCardForeground(room, Modifier.roomCardForeground(state, scope.geometry))
            Column(Modifier.fillMaxSize().countMeasures { Counters.roomMeasures++ }) {
                BasicText(
                    room.name,
                    Modifier.padding(start = 20.dp, top = 64.dp).roomName(state, scope.geometry),
                    TextStyle(OnImage, 36.sp, FontWeight.SemiBold),
                )
                Row(
                    Modifier.padding(20.dp).fillMaxWidth().roomContent(state),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(64.dp, 40.dp).clip(RoundedCornerShape(20.dp))
                            .background(if (room.lights > 0) Color(0xFFF2B33D) else Color(0x66FFFFFF)),
                    )
                    Spacer(Modifier.size(16.dp))
                    Box(Modifier.height(40.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color(0x40FFFFFF)))
                }
                LazyColumn(
                    Modifier.fillMaxSize().roomContent(state),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(12) { index ->
                        SideEffect { Counters.roomCardCompositions++ }
                        Box(
                            Modifier.fillMaxWidth().height(88.dp).clip(RoundedCornerShape(20.dp))
                                .background(Color(0x26FFFFFF)).testTag("room-card-$index").clickable { },
                        ) {
                            BasicText(
                                "Card ${index + 1}",
                                Modifier.align(Alignment.CenterStart).padding(start = 20.dp),
                                TextStyle(OnImage, 17.sp),
                            )
                        }
                    }
                }
            }
        }
    }
}
