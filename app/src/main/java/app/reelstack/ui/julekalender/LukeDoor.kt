package app.reelstack.ui.julekalender

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import app.reelstack.ui.components.tvCardPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.zIndex
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.reelstack.R
import app.reelstack.data.julekalender.DoorStyle
import app.reelstack.data.julekalender.JulekalenderTheme
import app.reelstack.data.julekalender.Luke
import app.reelstack.data.julekalender.LukeState
import app.reelstack.ui.components.MediaArtwork
import app.reelstack.ui.theme.LocalMotionEnabled
import app.reelstack.ui.theme.landSpec
import app.reelstack.ui.theme.motionSpec
import kotlin.math.abs

/** Resting angle of an opened door: ajar, with the picture of the episode showing in the gap. */
internal const val AjarDegrees = -62f

/** Angle a door reaches while the camera walks in: past the point where its back is hidden. */
internal const val WideOpenDegrees = -112f

/** Width divided by height of a door: every door is an upright rectangle, 3 wide to 4 tall, like a door in a wall. */
@Suppress("UnusedReceiverParameter")
internal val DoorStyle.aspect: Float
    get() = 0.75f

/** A door's outline: a rectangle with softly rounded corners; the theme shows in the leaf's painting, not in its outline. */
private val DoorOutline = RoundedCornerShape(14.dp)

/** One outline for every style, so the ring that follows focus and the clipped picture always agree with it. */
@Suppress("UNUSED_PARAMETER")
internal fun doorShape(style: DoorStyle): Shape = DoorOutline

/** Resting angle of a door whose episode has been started but not finished: just ajar, a glimpse of the picture. */
internal const val StartedDegrees = -26f

/** Whether the episode behind [luke] has been started and not finished: the door shows it, and the info box says how much is left. */
internal fun Luke.started(): Boolean {
    if (state == LukeState.OPENED) return false
    val progress = episode?.progress ?: return false
    return progress > 0.01f && progress < 0.97f
}

/** How much of a door's episode is watched before its picture becomes the door's face. */
private const val FaceProgress = 0.08f

/** What a door grows to when it has focus. */
internal const val FocusScale = 1.06f

/** A door fills this much of its cell, which leaves the scene readable between the doors. */
internal const val DoorFill = 0.97f

/** Every door has the same calm proportions. */
private const val FrostAspect = 0.75f

/** The picture behind an opened door and during the walk in: the episode's own still. */
internal fun app.reelstack.data.model.LibraryMedia.doorPictureUrl(): String? = thumbnailUrl ?: artworkUrl ?: backdropUrl

/**
 * One door of the calendar.
 *
 * The leaf hangs on its left edge and turns with a real 3D rotation; behind it is the picture of the
 * episode (or a warm gradient). [swing] lets the page drive the angle during the walk-in; without
 * it the door rests at 0 degrees, or [AjarDegrees] once opened. Everything that moves is read in a
 * graphics layer or a draw block, so a door never recomposes for a frame of its own motion.
 *
 * A gold star marks today's date. The white outline follows remote focus. A locked door has muted paper
 * and brown ink. A watched door shows its picture with a seal; a started one shows its picture and progress.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LukeDoor(
    luke: Luke,
    theme: JulekalenderTheme,
    focused: Boolean,
    today: Boolean,
    modifier: Modifier = Modifier,
    swing: (() -> Float)? = null,
    /** Opened earlier in this visit: stays ajar although the server has not yet counted it as opened. */
    ajar: Boolean = false,
    shakeKey: Int = 0,
    numberScale: Float = 1f,
    focusModifier: Modifier = Modifier,
    onBounds: (Rect) -> Unit = {},
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
) {
    val motion = LocalMotionEnabled.current
    val palette = theme.palette
    val style = theme.door
    val shape = remember(style) { doorShape(style) }
    val density = LocalDensity.current.density
    val started = luke.started()
    val rest = animateFloatAsState(0f, landSpec(motion), label = "door-rest")
    val angle: () -> Float = { swing?.invoke() ?: rest.value }
    val scale = animateFloatAsState(if (focused && motion) FocusScale else 1f, motionSpec(motion, 160), label = "door-focus")
    var hasFocus by remember { mutableStateOf(false) }
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val ring = animateFloatAsState(if (hasFocus && windowFocused) 1f else 0f, motionSpec(motion, 160), label = "door-ring")
    val shake = remember { Animatable(0f) }
    val shakeStep = motionSpec<Float>(true, 60)
    LaunchedEffect(shakeKey) {
        if (shakeKey > 0 && motion) {
            for (to in listOf(-9f, 8f, -6f, 4f, 0f)) shake.animateTo(to * density, shakeStep)
        }
    }
    val watched = luke.state == LukeState.OPENED
    // The episode's picture is the face of a door that has been watched or begun; during the walk it is what lies behind.
    // A few seconds in is not yet a begun door: the picture becomes its face only once a good part is watched.
    val begun = started && (luke.episode?.progress ?: 0f) >= FaceProgress
    val pictureFace = (watched || begun) && swing == null
    val showPicture = watched || begun || swing != null
    val pictureUrl = luke.episode?.doorPictureUrl()
    val doorTitle = stringResource(R.string.julekalender_door_title, luke.number)
    val todayLabel = if (today) stringResource(R.string.julekalender_today_tag) else null
    val measurer = rememberTextMeasurer()
    val night = pal(palette.night)
    val warm = pal(palette.warm)
    val accent = pal(palette.accent)
    val missing = luke.state == LukeState.MISSING
    val locked = luke.state == LukeState.LOCKED
    val lit = luke.state == LukeState.READY || luke.state == LukeState.TODAY
    val numberColor = when {
        watched || begun -> Cream
        locked || missing -> PaperInkLocked
        else -> PaperInk
    }
    val leafAlpha = when { missing -> 0.22f; locked -> 0.95f; else -> 1f }
    val lifted = !locked && !missing

    Box(modifier.zIndex(if (hasFocus) 1f else 0f), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxSize(DoorFill), contentAlignment = Alignment.Center) {
            Box(
                Modifier
                    .aspectRatio(FrostAspect)
                    .onGloballyPositioned { onBounds(it.boundsInRoot()) }
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                        translationX = shake.value
                    }
                    .then(focusModifier)
                    .testTag("luke-${luke.number}")
                    .onFocusChanged { hasFocus = it.hasFocus }
                    .semantics {
                        contentDescription = doorTitle
                        if (todayLabel != null) stateDescription = todayLabel
                    }
                    .tvCardPress(onClick, onLongClick)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() }, indication = null,
                        enabled = true, onClick = onClick, onLongClick = onLongClick,
                    )
            ) {
                // What the door hides: the picture, or a warm light when the episode has none.
                // The paper hides it, so the warm light only shows as the door opens.
                Box(
                    Modifier.matchParentSize().clip(shape)
                        .drawBehind {
                            val open = (-angle() / abs(AjarDegrees)).coerceIn(0f, 1f)
                            val shown = if (swing != null) 1f else open
                            if (pictureFace) drawRect(night)
                            else if (shown > 0f) drawRect(Brush.linearGradient(listOf(warm.a(shown), accent.a(shown))))
                        }
                        .drawWithContent {
                            drawContent()
                            val open = (-angle() / abs(AjarDegrees)).coerceIn(0f, 1.8f)
                            if (open > 0f) {
                                drawRect(Brush.radialGradient(listOf(warm.a(0.55f * open.coerceAtMost(1f)), Color.Transparent),
                                    center = Offset(size.width * 0.15f, size.height * 0.5f), radius = size.maxDimension * 0.9f))
                            }
                        },
                ) {
                    if (showPicture && pictureUrl != null) {
                        MediaArtwork(pictureUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, protectAspectRatio = false,
                            source = luke.episode?.source, crossfadeDurationMillis = 0)
                    }
                }
                // The leaf, hinged on the left.
                Box(
                    Modifier.matchParentSize()
                        .graphicsLayer {
                            val a = angle()
                            rotationY = a
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            cameraDistance = 14f * density
                            alpha = leafAlpha * (1f - ((abs(a) - 78f) / 22f).coerceIn(0f, 1f))
                            // Paper lies a little off the page; a translucent leaf would show its own shadow, so only solid ones.
                            if (lifted && !pictureFace) {
                                this.shape = shape
                                shadowElevation = 5.dp.toPx()
                            }
                        }
                        .clip(shape)
                        .drawWithCache {
                            val outline = shape.createOutline(size, layoutDirection, this)
                            val number = measurer.measure(
                                AnnotatedString(luke.number.toString()),
                                TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold,
                                    fontSize = (size.width * (if (watched) 0.18f else 0.34f) * numberScale).toSp(), color = numberColor),
                            )
                            val numberAt = if (watched) Offset(size.width * 0.10f, size.width * 0.06f)
                            else Offset((size.width - number.size.width) / 2f, (size.height - number.size.height) / 2f)
                            val hairline = Stroke(1.5.dp.toPx())
                            onDrawBehind {
                                if (pictureFace) {
                                    // The picture as the face, dimmed so the number reads; a watched door a little more.
                                    drawRect(Brush.verticalGradient(listOf(Color.Black.a(if (watched) 0.22f else 0.30f),
                                        Color.Black.a(if (watched) 0.38f else 0.45f))))
                                } else {
                                    drawPaperLeaf(today = lit && today, locked = locked || missing)
                                }
                                drawText(number, topLeft = numberAt)
                                // The cut edge of the paper catches the light; a picture face only gets a fine line.
                                drawOutline(outline, Color.White.a(if (pictureFace) 0.20f else 0.50f), style = hairline)
                                // A watched door is taken: a clear seal in the middle of the whole picture.
                                if (watched) {
                                    val r = size.width * 0.21f
                                    drawCircle(Cream.a(0.94f), radius = r, center = center)
                                    drawCheck(PaperInk, center, r * 1.05f)
                                }
                                if (today) {
                                    val at = Offset(size.width * 0.77f, size.height * 0.18f)
                                    val radius = size.width * 0.14f
                                    fiveStar(at, radius, StarEdge)
                                    fiveStar(at, radius * 0.77f, StarGold)
                                }
                            }
                        },
                )
                // A dark outer edge keeps the white focus ring visible on pale artwork.
                Box(Modifier.matchParentSize().drawWithCache {
                    val outline = shape.createOutline(size, layoutDirection, this)
                    val ringStroke = Stroke(3.dp.toPx())
                    val outerStroke = Stroke(6.dp.toPx())
                    onDrawBehind {
                        val a = ring.value
                        if (a > 0.001f) {
                            drawOutline(outline, Color.Black.a(0.55f * a), style = outerStroke)
                            drawOutline(outline, Color.White.a(0.95f * a), style = ringStroke)
                        }
                    }
                })
                // Started but not finished: how far, on a bar along the foot of the door, over the leaf.
                if (started && swing == null) {
                    val progress = (luke.episode?.progress ?: 0f).coerceIn(0f, 1f)
                    Box(Modifier.align(Alignment.BottomCenter).padding(start = 10.dp, end = 10.dp, bottom = 8.dp)
                        .fillMaxWidth().height(3.dp).clip(RoundedCornerShape(50)).background(Color.White.a(0.22f)).testTag("luke-started")) {
                        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(warm))
                    }
                }
            }
        }
    }
}

/** A small, light check mark centred on [at], [size] wide. */
private fun DrawScope.drawCheck(color: Color, at: Offset, size: Float) {
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(at.x - size * 0.5f, at.y)
        lineTo(at.x - size * 0.12f, at.y + size * 0.38f)
        lineTo(at.x + size * 0.55f, at.y - size * 0.4f)
    }
    drawPath(path, color, style = Stroke(width = size * 0.16f, cap = androidx.compose.ui.graphics.StrokeCap.Round,
        join = androidx.compose.ui.graphics.StrokeJoin.Round))
}

/** Paper, ink and the gilt star on today's door. */
private val Cream = Color(0xFFFFF6E4)
private val PaperInk = Color(0xFF8A2B22)
private val PaperInkLocked = Color(0xFF554632)
private val StarEdge = Color(0xFF79501B)
private val StarGold = Color(0xFFFFCC69)

/**
 * The face of a closed door: a leaf of ivory paper, lit a little from the top right like a sheet on a wall.
 * Today's sheet is brighter and warmer; a locked one is greyer card.
 */
private fun DrawScope.drawPaperLeaf(today: Boolean, locked: Boolean) {
    val (light, dark) = when {
        today -> Color(0xFFFFF6E3) to Color(0xFFF6DFB0)
        locked -> Color(0xFFD9CDB6) to Color(0xFFC8B998)
        else -> Color(0xFFF6ECD9) to Color(0xFFE6D6B8)
    }
    drawRect(Brush.linearGradient(listOf(light, dark), start = Offset(size.width * 0.65f, 0f), end = Offset(size.width * 0.35f, size.height)))
    // A breath of shade towards the foot, so the sheet does not look printed flat.
    drawRect(Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.a(0.06f)))
}
