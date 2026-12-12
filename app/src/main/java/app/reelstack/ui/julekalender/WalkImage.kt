package app.reelstack.ui.julekalender

import android.content.Context
import androidx.compose.ui.unit.IntSize
import app.reelstack.data.model.ServiceKind
import app.reelstack.ui.components.artworkRequest
import coil3.SingletonImageLoader
import coil3.request.ImageRequest

/**
 * The request for the picture the walk into a door grows to the whole screen. The overlay's
 * `MediaArtwork` builds exactly this request (same url, size and server headers), so what
 * [prefetchWalkImage] has decoded is found in the memory cache when the walk starts.
 */
internal fun walkImageRequest(context: Context, url: String, source: ServiceKind?, size: IntSize): ImageRequest =
    artworkRequest(context, url, 0, source, 0, false, size)

/** Where prefetch requests go; a test replaces it to see them. */
internal var walkImageEnqueue: (Context, ImageRequest) -> Unit = { context, request ->
    SingletonImageLoader.get(context).enqueue(request)
}

/** Starts decoding the walk picture at screen size, ahead of the walk. */
internal fun prefetchWalkImage(context: Context, url: String, source: ServiceKind?, size: IntSize) {
    walkImageEnqueue(context, walkImageRequest(context, url, source, size))
}
