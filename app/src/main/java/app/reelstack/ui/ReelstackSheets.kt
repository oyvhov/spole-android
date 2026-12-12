package app.reelstack.ui
import app.reelstack.ui.components.focusOutline
import app.reelstack.ui.components.focusRing
import app.reelstack.ui.components.SpoleSecondaryButton

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import app.reelstack.data.model.ContentDetails
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import app.reelstack.ui.components.ServiceSymbol
import app.reelstack.data.model.resolvedMediaType
import app.reelstack.data.model.canRequest
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.focusGroup
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import app.reelstack.data.network.EndpointValidator
import app.reelstack.data.network.readableMessage
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.reelstack.R
import app.reelstack.data.model.IncomingState
import app.reelstack.data.model.ServiceKind
import app.reelstack.data.model.UpcomingMedia
import app.reelstack.data.model.canRequestType
import app.reelstack.ui.theme.Caution
import app.reelstack.ui.theme.Ink
import app.reelstack.ui.theme.Muted
import app.reelstack.ui.theme.Primary
import app.reelstack.ui.theme.PrimarySoft
import app.reelstack.ui.theme.Success
import app.reelstack.ui.theme.SurfaceRaised
import app.reelstack.ui.theme.Warning
import app.reelstack.ui.components.MediaArtwork
import app.reelstack.ui.components.DetailTextSkeleton
import app.reelstack.ui.components.RequestIdentity
import app.reelstack.ui.components.ServiceLogo
import app.reelstack.ui.components.SheetToolbar
import app.reelstack.ui.components.StableSheetDialog
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.style.TextOverflow
import app.reelstack.ui.theme.SpoleMotion
import app.reelstack.ui.theme.motionTween

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReelstackSheets(
    state: ReelstackUiState,
    connectionDraft: ConnectionDraft?,
    onDismiss: () -> Unit,
    onPlaybackToggle: (String) -> Unit,
    onConnectionNameChange: (String) -> Unit,
    onConnectionUrlChange: (String) -> Unit,
    onConnectionTokenChange: (String) -> Unit,
    onConnectionUserIdChange: (String) -> Unit,
    onConnectionAuthModeChange: (ConnectionAuthMode) -> Unit,
    onConnectionUsernameChange: (String) -> Unit,
    onConnectionPasswordChange: (String) -> Unit,
    onTestAndSaveConnection: () -> Unit,
    onRemoveConnection: (ServiceKind) -> Unit,
    onAddMedia: (String) -> Unit,
    onUpcomingClick: (String) -> Unit,
    onBackToCalendar: () -> Unit = {},
    onCalendarFollow: (ContentDetails) -> Unit = {},
    onCalendarTitle: (app.reelstack.data.model.CalendarTitle) -> Unit = {},
    onSeerrAccount: () -> Unit = {},
    onRequestSeason: (Int, Boolean) -> Unit = { _, _ -> },
    onRequestNotification: (Boolean) -> Unit = {},
    onConfirmRequest: () -> Unit = {},
    onCompanionLoginChange: (Boolean, String) -> Unit = { _, _ -> },
    onImportSetupLink: (String) -> Unit = {},
    onPickServer: (app.reelstack.data.network.DiscoveredServer) -> Unit = {},
    onConfirmAddress: ((() -> Unit)?) -> Unit = {},
    onPickLoginUser: (app.reelstack.data.network.PublicUser) -> Unit = {},
    onConnectionAlternateUrlChange: (String) -> Unit = {},
    onSeasonWatch: (Int, Boolean) -> Unit = { _, _ -> },
    onFavourite: (String, Boolean) -> Unit = { _, _ -> },
    onPlayed: (String, Boolean) -> Unit = { _, _ -> },
    onOfflineDownload: (app.reelstack.data.model.LibraryMedia, Int?, Int?, String?, String) -> Unit = { _, _, _, _, _ -> },
    onSeason: (String) -> Unit = {},
    onEpisodeSeries: () -> Unit = {},
    onEpisodeClick: (app.reelstack.data.model.LibraryMedia) -> Unit = {},
    onCancelConnection: () -> Unit = {},
    onPersonTitles: suspend (app.reelstack.data.model.CastMember, ServiceKind) -> List<app.reelstack.data.model.LibraryMedia> = { _, _ -> emptyList() },
    onPersonTitle: (app.reelstack.data.model.LibraryMedia) -> Unit = {},
    onSelectProfile: (app.reelstack.data.model.UserProfile) -> Unit = {},
    onOpenAddProfile: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onDeleteProfile: (app.reelstack.data.model.UserProfile) -> Unit = {},
    onSubmitPin: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onRecoverPinWithPassword: (String, String) -> Unit = { _, _ -> },
    onAddKidUser: (app.reelstack.data.network.PublicUser, String) -> Unit = { _, _ -> },
    onAddKidManual: (String, String, String?) -> Unit = { _, _, _ -> },
    onDetailBack: () -> Boolean = { false },
    onSessionSelected: (String) -> Unit = {},
    onPersonPageTitle: (String) -> Unit = {},
    onWithdraw: (String) -> Unit = {},
    onNotify: (String, Boolean) -> Unit = { _, _ -> },
    onRelated: (String) -> Unit = {},
    onSeerrPerson: (Int) -> Unit = {},
    onRequestEdition: (Boolean) -> Unit = {},
    onRequestProfile: (Int) -> Unit = {},
    onRequestFolder: (String) -> Unit = {},
    onLoadJulekalendrar: (Boolean) -> Unit = {},
    onOpenJulekalender: (String) -> Unit = {},
    onRemoveJulekalenderFromContinue: (String) -> Unit = {},
    onUnhideJulekalender: (String) -> Unit = {},
    julekalenderDate: () -> java.time.LocalDate = { java.time.LocalDate.now() },
) {
    val sheet = state.activeSheet ?: return
    // The profile menu is an anchored popup owned by the shell. Falling through to the dialog here
    // would open an empty sheet behind it.
    if (sheet is AppSheet.ProfileSwitcher) return
    if (sheet is AppSheet.PinPrompt) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = onDismiss,
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.75f))
                    .focusProperties { canFocus = false }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier.focusProperties { canFocus = false }.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                ) {
                    app.reelstack.ui.components.PinEntrySheet(
                        title = if (sheet.isSetup) stringResource(R.string.profile_set_pin_title) else stringResource(R.string.profile_enter_pin_title),
                        subtitle = if (sheet.isSetup) stringResource(R.string.profile_set_pin_subtitle) else stringResource(R.string.profile_enter_pin_subtitle),
                        error = state.pinError,
                        lockoutSeconds = state.pinLockoutSeconds,
                        isSetup = sheet.isSetup,
                        onPinComplete = { pin -> onSubmitPin(pin, sheet.targetProfileId, sheet.isSetup) },
                        onForgotPin = if (!sheet.isSetup) { pass -> onRecoverPinWithPassword(pass, sheet.targetProfileId) } else null,
                        onCancel = onDismiss,
                    )
                }
            }
        }
        return
    }
    val sheetContentStates = rememberSaveableStateHolder()
    val tvDetails = sheet is AppSheet.TitleDetails &&
        (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK) ==
        android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    // A person's page is a page like a title's: the whole screen on a television, tall on a phone.
    val personPage = sheet is AppSheet.Person
    val tvPerson = personPage && (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and
        android.content.res.Configuration.UI_MODE_TYPE_MASK) == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
    val phoneDetails = sheet is AppSheet.TitleDetails && !tvDetails &&
        !app.reelstack.ui.layout.WindowLayoutPolicy(configuration.screenWidthDp.toFloat(),
            configuration.screenHeightDp.toFloat()).useSideBySideMedia
    var openingDetails by remember(state.contentDetails?.key, state.contentDetails?.source) { mutableStateOf(state.contentDetails) }
    if (openingDetails?.title.isNullOrBlank() && state.contentDetails?.loading == false) openingDetails = state.contentDetails
    val cinematicPhone = useMobileCinematicDetails(openingDetails) && phoneDetails
    val returnFromTitle: () -> Boolean = {
        if (onDetailBack()) true else if (state.returnToCalendar) { onBackToCalendar(); true } else false
    }
    // A film request is one decision and gets a small sheet; seasons need the full height.
    val filmRequest = sheet is AppSheet.RequestComposer && state.requestDraft?.media?.mediaType != "tv"
    val tvSheet = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and
        android.content.res.Configuration.UI_MODE_TYPE_MASK) == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
    StableSheetDialog(dismissEnabled = state.requestDraft?.sending != true, onDismiss = onDismiss,
        maxWidthDp = if (filmRequest && tvSheet) 600f else null,
        maxHeightDp = if (filmRequest) (if (tvSheet) 420f else 500f) else null,
        fullScreen = tvDetails || tvPerson || sheet is AppSheet.Julekalender,
        expanded = phoneDetails || (personPage && !tvPerson),
        compact = sheet is AppSheet.ConnectionEditor &&
            state.connections.any { it.kind == connectionDraft?.kind && it.baseUrl.isNotBlank() } &&
            connectionDraft?.simpleSetup != true,
        onCloseStarted = { if (connectionDraft?.simpleSetup == true) onCancelConnection() },
        onBack = if (sheet is AppSheet.TitleDetails || personPage) returnFromTitle else null) { entered, closing, close ->
        // Toolbar close and the remote Back use the same detail-history step.  A normal title
        // still closes exactly as before once there is no parent episode to restore.
        val closeOrReturn = {
            if ((sheet is AppSheet.TitleDetails || personPage) && returnFromTitle()) Unit else close()
        }
        val detailScroll = androidx.compose.runtime.key(sheet, state.contentDetails?.source) { rememberScrollState() }
        Box(Modifier.fillMaxSize().testTag("sheet-viewport")) {
        Column(Modifier.fillMaxSize()) {
            if (!tvDetails && !tvPerson && !cinematicPhone && (sheet is AppSheet.TitleDetails || sheet is AppSheet.SessionDetails || personPage)) {
                SheetToolbar(
                    title = if (sheet is AppSheet.SessionDetails) stringResource(R.string.home_now_playing) else "",
                    closeDescription = stringResource(R.string.details_close), onClose = closeOrReturn, enabled = !closing,
                    onBack = if (state.returnToCalendar) onBackToCalendar else null,
                    page = tvDetails,
                    compact = sheet is AppSheet.TitleDetails || personPage,
                )
            }
            Box(
                Modifier.weight(1f).fillMaxWidth(),
            ) {
            when (sheet) {
                AppSheet.RequestComposer -> RequestComposer(state, onRequestSeason, onRequestNotification,
                    onConfirmRequest, close, { state.requestDraft?.media?.id?.let(onAddMedia) }, onSeerrAccount,
                    onSeasonWatch = onSeasonWatch, entered = entered,
                    onEdition = onRequestEdition, onProfile = onRequestProfile, onFolder = onRequestFolder)
                is AppSheet.SessionDetails -> SessionDetailsContent(state.sessions, sheet.sessionKey,
                    state.pendingSessionKey, state.configuredCount == 0, detailScroll,
                    onPlaybackToggle, onSessionSelected,
                    unavailable = state.playbackUnavailableSources.any { sheet.sessionKey.startsWith("${it.name}:") })
                is AppSheet.TitleDetails -> state.contentDetails?.let { details ->
                    androidx.compose.runtime.key(details.key, details.source) {
                        RichTitleDetailsSheet(state = state, onAddMedia = onAddMedia,
                            onSeerrAccount = onSeerrAccount, scroll = detailScroll, entered = entered, onCalendarFollow = onCalendarFollow,
                            onFavourite = onFavourite, onPlayed = onPlayed, onSeason = onSeason, onEpisodeSeries = onEpisodeSeries,
                            onOfflineDownload = onOfflineDownload,
                            onPersonTitles = onPersonTitles, onPersonTitle = onPersonTitle, onEpisodeClick = onEpisodeClick,
                            onWithdraw = onWithdraw, onNotify = onNotify, onRelated = onRelated, onSeerrPerson = onSeerrPerson,
                            onOpenJulekalender = onOpenJulekalender, onLoadJulekalendrar = onLoadJulekalendrar)
                    }
                }
                is AppSheet.Julekalender -> app.reelstack.ui.julekalender.JulekalenderSheetContent(
                    state, sheet.key, julekalenderDate(), onLoadJulekalendrar, closeOrReturn,
                    onRemoveFromContinue = { onRemoveJulekalenderFromContinue(sheet.key) },
                    onUnhide = { onUnhideJulekalender(sheet.key) })
                is AppSheet.Person -> androidx.compose.runtime.key(sheet.id) {
                    PersonSheet(state.personPage, onTitle = onPersonPageTitle)
                }
                AppSheet.UpcomingCalendar -> sheetContentStates.SaveableStateProvider("calendar") {
                    UpcomingCalendarSheet(state.upcoming, onUpcomingClick, close, undated = state.calendarUndated, error = state.upcomingError, loading = state.isRefreshing, onTitleClick = onCalendarTitle)
                }
                is AppSheet.ConnectionEditor -> connectionDraft?.let {
                    if (it.simpleSetup) CombinedSetupSheet(it, onConnectionUrlChange,
                        { url -> onCompanionLoginChange(true, url) }, onTestAndSaveConnection, close,
                        onConnectionAuthModeChange, onConnectionUsernameChange, onConnectionPasswordChange,
                        { enabled -> onCompanionLoginChange(enabled, it.companionUrl) }, onImportSetupLink,
                        onPickUser = onPickLoginUser)
                    else ConnectionEditorSheet(
                        draft = it,
                        configured = state.connections.firstOrNull { item -> item.kind == it.kind }?.baseUrl?.isNotBlank() == true,
                        discovered = state.discoveredServers.filter { server -> server.kind.name == it.kind.name },
                        onPickServer = onPickServer,
                        onConfirmAddress = onConfirmAddress,
                        onPickUser = onPickLoginUser,
                        onDismiss = close,
                        onNameChange = onConnectionNameChange,
                        onUrlChange = onConnectionUrlChange,
                        onTokenChange = onConnectionTokenChange,
                        onUserIdChange = onConnectionUserIdChange,
                        onAlternateUrlChange = onConnectionAlternateUrlChange,
                        onAuthModeChange = onConnectionAuthModeChange,
                        onCompanionLoginChange = onCompanionLoginChange,
                        onUsernameChange = onConnectionUsernameChange,
                        onPasswordChange = onConnectionPasswordChange,
                        onTestAndSave = onTestAndSaveConnection,
                        onRemove = { onRemoveConnection(it.kind) },
                        setupLink = if (it.kind == ServiceKind.JELLYFIN) runCatching {
                            app.reelstack.data.network.SetupLink(
                                state.connections.first { connection -> connection.kind == ServiceKind.JELLYFIN }.baseUrl,
                                state.connections.firstOrNull { connection -> connection.kind == ServiceKind.SEERR }?.baseUrl.orEmpty()
                            ).encode()
                        }.getOrNull() else null,
                    )
                }
                AppSheet.ProfileSwitcher, is AppSheet.PinPrompt -> Unit
                AppSheet.AddProfile -> app.reelstack.ui.sheets.AddProfileSheet(
                    publicUsers = state.publicUsers,
                    loading = state.loadingPublicUsers,
                    error = state.addProfileError,
                    hasServer = state.addProfileHasServer,
                    servers = state.addProfileServers.map { server ->
                        app.reelstack.ui.sheets.KidServerOption(
                            kind = server.kind,
                            baseUrl = server.baseUrl,
                            label = when (server.kind) {
                                ServiceKind.EMBY -> "Emby"
                                else -> "Jellyfin"
                            },
                        )
                    },
                    onAddUser = onAddKidUser,
                    onAddManual = onAddKidManual,
                    onDismiss = close,
                )
            }
            }
        }
        if (cinematicPhone) SheetToolbar("", stringResource(R.string.details_close), closeOrReturn,
            enabled = !closing, onBack = if (state.returnToCalendar) onBackToCalendar else null,
            compact = true)
        }
    }
}

@Composable
private fun useMobileCinematicDetails(details: ContentDetails?): Boolean {
    if (details == null) return false
    val config = androidx.compose.ui.platform.LocalConfiguration.current
    val options = app.reelstack.ui.theme.LocalPersonalization.current
    return (config.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK) != android.content.res.Configuration.UI_MODE_TYPE_TELEVISION &&
        !app.reelstack.ui.layout.WindowLayoutPolicy(config.screenWidthDp.toFloat(), config.screenHeightDp.toFloat()).useSideBySideMedia &&
        options.detailBackdrop && !options.highContrast &&
        (details.source in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY) || details.backdropUrl != null)
}

@Composable
private fun DetailSheetSkeleton() {
    // One quiet, viewport-sized loading state. Do not expose partial metadata and then
    // move the same paragraphs repeatedly as the detail response completes.
    Column(Modifier.fillMaxSize().testTag("detail-loading")
        .padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(17.dp)) {
            Box(Modifier.width(116.dp).height(174.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceRaised))
            Column(Modifier.weight(1f).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.width(70.dp).height(9.dp).clip(CircleShape).background(SurfaceRaised))
                Box(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(6.dp)).background(SurfaceRaised))
                Box(Modifier.fillMaxWidth(0.65f).height(22.dp).clip(RoundedCornerShape(6.dp)).background(SurfaceRaised))
            }
        }
        DetailTextSkeleton(Modifier.fillMaxWidth())
        DetailTextSkeleton(Modifier.fillMaxWidth())
    }
}

@Composable
internal fun RichTitleDetailsSheet(state: ReelstackUiState, onAddMedia: (String) -> Unit, onSeerrAccount: () -> Unit,
    scroll: ScrollState, entered: Boolean, onFavourite: (String, Boolean) -> Unit = { _, _ -> },
    onPlayed: (String, Boolean) -> Unit = { _, _ -> }, onSeason: (String) -> Unit = {}, onEpisodeSeries: () -> Unit = {},
    onOfflineDownload: (app.reelstack.data.model.LibraryMedia, Int?, Int?, String?, String) -> Unit = { _, _, _, _, _ -> },
    onPersonTitles: suspend (app.reelstack.data.model.CastMember, ServiceKind) -> List<app.reelstack.data.model.LibraryMedia> = { _, _ -> emptyList() },
    onPersonTitle: (app.reelstack.data.model.LibraryMedia) -> Unit = {},
    onEpisodeClick: (app.reelstack.data.model.LibraryMedia) -> Unit = {},
    onCalendarFollow: (ContentDetails) -> Unit = {},
    onWithdraw: (String) -> Unit = {},
    onNotify: (String, Boolean) -> Unit = { _, _ -> },
    onRelated: (String) -> Unit = {},
    onSeerrPerson: (Int) -> Unit = {},
    onOpenJulekalender: (String) -> Unit = {},
    onLoadJulekalendrar: (Boolean) -> Unit = {}) {
    val details = state.contentDetails ?: return
    // Freeze the opening artwork and title. Late metadata must not replace or resize the hero.
    var opening by remember(details.key) { mutableStateOf(details) }
    // A launcher may open before any title/artwork is cached. Adopt its first actual metadata.
    if (opening.title.isBlank() && !details.loading) opening = details
    val ready = entered && !details.loading
    val metadataAlpha by animateFloatAsState(if (ready) 1f else 0f, motionTween(SpoleMotion.ChangeMs), label = "metadata-reveal")
    val discoverMedia = state.knownDiscoverMedia.firstOrNull { it.id == details.key }
    val mediaType = resolvedMediaType(opening.mediaType, opening.subtitle)
    val isMovie = mediaType == "Movie"
    val usePoster = isMovie || mediaType == "Series" || opening.source == ServiceKind.SEERR
    val visibleFacts = details.facts.filterNot { it == details.source?.displayName }.distinct()
    val tv = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK) ==
        android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
    val isSeries = mediaType == "Series"
    val wideDetail = isSeries || mediaType == "Episode" || mediaType == "Season"
    val cinematicPhone = useMobileCinematicDetails(opening)
    // Facts, synopsis and actions share the reading column on TV so all content can be reached.
    val synopsis: @Composable () -> Unit = {
        app.reelstack.ui.components.ExpandableSynopsis(
            identity = details.key,
            title = when {
                isMovie -> stringResource(R.string.details_about_movie)
                mediaType == "Episode" -> stringResource(R.string.details_about_episode)
                mediaType == "Series" -> stringResource(R.string.details_about_series)
                else -> stringResource(R.string.details_about_title)
            },
            overview = details.overview?.takeIf { it.isNotBlank() },
            loading = details.loading,
            compact = tv,
        )
    }
    val castBlock: @Composable () -> Unit = {
        if (details.cast.isNotEmpty()) {
            Text(stringResource(R.string.details_cast), style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = if (tv) 12.dp else 18.dp, bottom = 12.dp))
            app.reelstack.ui.components.CastRail(details.cast, details.source, onPersonTitles, onPersonTitle, onSeerrPerson,
                endBleed = if (tv) app.reelstack.ui.components.DetailPageEndMargin else 0.dp)
        }
    }
    // What can be done with a Seerr title, as words: ask for it, withdraw your own waiting
    // request, and turn the alert for it on or off. No filled buttons.
    // Every request for this title, standard and 4K. One request reads as plain words; several name
    // their seasons or edition, so a withdrawal can only ever reach the one it says.
    val trackedHere = state.trackedRequests.filter { discoverMedia != null && it.mediaId == discoverMedia.remoteId &&
        it.mediaType == discoverMedia.mediaType }
    val requestParts = trackedHere.associate { tracked ->
        tracked.key to if (trackedHere.size < 2) null else listOfNotNull(
            tracked.seasons.sorted().takeIf { it.isNotEmpty() }?.let {
                androidx.compose.ui.res.pluralStringResource(R.plurals.my_requests_seasons, it.size, it.joinToString(", ")) },
            "4K".takeIf { tracked.is4k }).joinToString(" · ").ifBlank { null }
    }
    val alertContext = androidx.compose.ui.platform.LocalContext.current
    var pendingAlert by remember(details.key) { mutableStateOf<String?>(null) }
    val alertPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {
        pendingAlert?.let { key -> onNotify(key, true) }
        pendingAlert = null
    }
    val canAsk = discoverMedia != null && discoverMedia.canRequest && (state.configuredCount == 0 ||
        state.accounts[ServiceKind.SEERR]?.let { discoverMedia.mediaType == "tv" || !it.isPersonal || it.canRequestType(discoverMedia.mediaType ?: "movie") } == true)
    // Withdrawing removes the request in Seerr, so it is asked once before anything is sent.
    var confirmWithdraw by remember(details.key) { mutableStateOf<app.reelstack.data.model.TrackedRequest?>(null) }
    confirmWithdraw?.let { request ->
        WithdrawConfirm(listOfNotNull(request.title, requestParts[request.key]).joinToString(" · "),
            onConfirm = { confirmWithdraw = null; onWithdraw(request.key) }, onKeep = { confirmWithdraw = null })
    }
    val seerrActions = buildList {
        if (canAsk && discoverMedia != null) {
            val adding = discoverMedia.id in state.requestingMediaIds
            val needsAccount = state.connections.any { it.kind == ServiceKind.SEERR && it.baseUrl.isNotBlank() } &&
                state.accounts[ServiceKind.SEERR]?.isPersonal != true
            add(app.reelstack.ui.components.TextAction(stringResource(when {
                adding -> R.string.media_adding
                needsAccount -> R.string.media_login_add
                discoverMedia.mediaType == "tv" -> R.string.title_action_request_seasons
                else -> R.string.title_action_request
            }), if (discoverMedia.mediaType == "tv") app.reelstack.ui.components.SpoleIcons.ListLines else app.reelstack.ui.components.SpoleIcons.Add,
                "title-request") { if (adding) Unit else if (needsAccount) onSeerrAccount() else onAddMedia(discoverMedia.id) })
        }
        trackedHere.forEach { tracked ->
            val part = requestParts[tracked.key]
            if (tracked.requestId != null && !tracked.availabilityOnly && tracked.stage == app.reelstack.data.model.RequestStage.REQUESTED)
                add(app.reelstack.ui.components.TextAction(listOfNotNull(stringResource(R.string.title_action_withdraw), part).joinToString(" · "),
                    app.reelstack.ui.components.SpoleIcons.Close, if (part == null) "title-withdraw" else "title-withdraw-${tracked.key}") {
                    confirmWithdraw = tracked
                })
            add(app.reelstack.ui.components.TextAction(
                listOfNotNull(stringResource(if (tracked.notify) R.string.title_action_notify_on else R.string.title_action_notify_off), part)
                    .joinToString(" · "),
                if (tracked.notify) app.reelstack.ui.components.SpoleIcons.Bell else app.reelstack.ui.components.SpoleIcons.BellOff,
                if (part == null) "title-notify" else "title-notify-${tracked.key}") {
                // Turning an alert on asks Android first, as the old request card did.
                if (!tracked.notify && android.os.Build.VERSION.SDK_INT >= 33 &&
                    !app.reelstack.background.LibraryNotifications.allowed(alertContext)) {
                    pendingAlert = tracked.key
                    alertPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                } else onNotify(tracked.key, !tracked.notify)
            })
        }
    }
    val relatedBlock: @Composable () -> Unit = {
        listOf(R.string.title_similar to details.similar, R.string.title_recommended to details.recommended).forEach { (label, titles) ->
            if (titles.isEmpty()) return@forEach
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 18.dp, bottom = 12.dp).testTag(if (label == R.string.title_similar) "title-similar" else "title-recommended"))
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(titles.size, key = { titles[it].id }) { index ->
                    val width = (if (tv) 120.dp else 104.dp) * app.reelstack.ui.theme.LocalPersonalization.current.artworkSize.scale
                    if (tv) app.reelstack.ui.screens.NamedPoster(titles[index], { onRelated(titles[index].id) }, Modifier.width(width))
                    else app.reelstack.ui.screens.PosterOnlyCard(titles[index], { onRelated(titles[index].id) }, Modifier.width(width))
                }
            }
        }
    }
    val aside: @Composable () -> Unit = {
        DetailAside(details, opening, visibleFacts, tv)
    }
    val detailScope = androidx.compose.runtime.rememberCoroutineScope()
    var chosenAudio by remember(details.key) { mutableStateOf<Int?>(null) }
    var chosenSubtitle by remember(details.key) { mutableStateOf<Int?>(null) }
    var chosenVersion by remember(details.key) { mutableStateOf<String?>(null) }
    val seriesLinkFocus = remember(details.key) { androidx.compose.ui.focus.FocusRequester() }
    var synopsisReachable by remember(details.key) { mutableStateOf(false) }
    // On a television «Be om» leads the action group, before «Følg i kalenderen» and «Trailer», and takes the
    // start focus: the primary action is the one a reader came for (Apple: first, and the most prominent).
    val requestAction = if (tv) seerrActions.firstOrNull { it.tag == "title-request" } else null
    // The calendar may not be loaded when a series is opened straight from search; it is cached per day.
    LaunchedEffect(details.key, isSeries) {
        if (isSeries && state.julekalendrar.isEmpty()) onLoadJulekalendrar(false)
    }
    val calendar = if (isSeries) julekalenderFor(state, details.remoteId?.takeIf(String::isNotBlank)
        ?: details.source?.let { s -> details.key.removePrefix("${s.name.lowercase(java.util.Locale.ROOT)}-") }, details.source) else null
    val actions: @Composable () -> Unit = {
        TitleActionRow(state, details, chosenAudio, chosenSubtitle, chosenVersion, onFavourite, onPlayed,
            calendarKey = calendar?.key?.id, onOpenCalendar = onOpenJulekalender,
            leading = requestAction?.let { ask -> { app.reelstack.ui.components.TextActions(listOf(ask), focusFirst = calendar == null) } },
            onSeries = if (mediaType == "Episode" && state.seriesBrowse.seriesId.isNotBlank()) onEpisodeSeries else null,
            onOfflineDownload = onOfflineDownload, onCalendarFollow = onCalendarFollow,
            includePlayback = tv,
            seriesFocus = seriesLinkFocus,
            modifier = Modifier.onFocusChanged { if (tv && it.hasFocus && scroll.value > 0) {
                detailScope.launch { scroll.animateScrollTo(0) }
            } }.onPreviewKeyEvent { event ->
                // Up goes on to a synopsis with more to read; otherwise it only shows the top of the page.
                if (tv && event.key == androidx.compose.ui.input.key.Key.DirectionUp && !synopsisReachable) {
                    if (event.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) {
                        detailScope.launch { scroll.animateScrollTo(0) }
                    }
                    true
                } else false
            }.focusGroup())
    }
    if (tv) {
        app.reelstack.ui.components.TvCinematicDetails(details, scroll, opening = opening,
            compactHero = opening.source == ServiceKind.SEERR, heading = {
            app.reelstack.ui.components.DetailLogo(details, opening.title)
            if (mediaType == "Episode") Text(
                app.reelstack.ui.components.episodeLine(details.season, details.episode, opening.subtitle),
                style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)
                    .testTag("episode-series-name"))
            if (ready) {
                aside()
                app.reelstack.ui.components.TvDetailSynopsis(details) { synopsisReachable = it }
                actions()
                if (isSeries) SeriesPlayNote(state.seriesBrowse, details.key)
                app.reelstack.ui.components.TextActions(seerrActions.filterNot { it === requestAction }, Modifier.padding(top = 16.dp),
                    focusFirst = requestAction == null && calendar == null && detailPlaybackTarget(state, details) == null)
            } else {
                DetailTextSkeleton(Modifier.fillMaxWidth().padding(top = 24.dp).testTag("detail-loading"))
            }
        }) {
            if (ready) {
                SeriesEpisodes(state.seriesBrowse, details.key, onSeason, onEpisodeClick)
                castBlock()
                relatedBlock()
                if (!isSeries) MediaTrackChoices(details, chosenAudio, chosenSubtitle, chosenVersion,
                    { chosenAudio = it }, { chosenSubtitle = it }, { chosenVersion = it })
                details.error?.let { Text(it, color = Warning, modifier = Modifier.padding(top = 16.dp)) }
                details.statusTitle?.takeUnless { details.libraryAvailable }?.let {
                    Text(it, color = Muted, modifier = Modifier.padding(top = 16.dp))
                }
            }
        }
        return
    }
    val tvHeading: @Composable () -> Unit = {
        if (mediaType == "Episode") Text(opening.title, color = Muted,
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp).testTag("episode-series-name"))
        Text(if (mediaType == "Episode") app.reelstack.ui.components.episodeLine(details.season, details.episode, opening.subtitle) else opening.title, color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineMedium, modifier = Modifier.testTag("detail-title"))
        if (!isSeries && mediaType != "Episode") Text(app.reelstack.ui.components.episodeLine(details.season, details.episode, opening.subtitle),
            color = Muted, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 10.dp))
        if (wideDetail && ready) {
            aside()
            if (mediaType == "Episode") synopsis()
            actions()
        }
    }
    Column(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f).fillMaxWidth()) {
    val artOptions = app.reelstack.ui.theme.LocalPersonalization.current
    // A title with no backdrop of its own keeps the list's picture here, darkened like the backdrop would be,
    // rather than a flat page.
    val phoneBackdrop = details.backdropUrl ?: opening.artworkUrl?.takeIf(String::isNotBlank)
    if (!cinematicPhone && artOptions.detailBackdrop && !artOptions.highContrast && !artOptions.lightweightTv && phoneBackdrop != null) {
        MediaArtwork(phoneBackdrop, null, Modifier.matchParentSize().graphicsLayer { alpha = .22f },
            fallbackRes = opening.artworkRes, contentScale = ContentScale.Crop, source = details.source)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Ink.copy(alpha = .35f), Ink))))
    }
    app.reelstack.ui.components.DetailReadingLayout(tv, scroll, series = wideDetail, heading = tvHeading,
        cinematic = cinematicPhone, artwork = {
        Column {
            // The slot needs a shape before the picture arrives or the page would jump as it
            // loads, and the guess has to be the media type — but the guess is often wrong. A
            // series whose "poster" is really a landscape card left a third of the column as black
            // bars. So the guess holds only until the image reports its own proportions, and then
            // the frame becomes the picture's own; the blurred copy fills the difference in the
            // meantime, so the first paint is never a pair of black stripes either.
            //
            // Clamped, because a panorama or a bookmark-shaped image must not take the column with
            // it. Below Android 12 `blur` does nothing, and the brief letterbox that leaves is the
            // behaviour this page always had.
            var measured by remember(opening.key) { mutableStateOf<Float?>(null) }
            val slot = if (tv) { if (isSeries) 16f / 9f else if (usePoster) 2f / 3f else 16f / 9f }
                else measured ?: if (usePoster) 2f / 3f else 16f / 9f
            Box(Modifier.fillMaxWidth().aspectRatio(slot).clip(RoundedCornerShape(16.dp))) {
                if (!tv && measured == null) MediaArtwork(opening.artworkUrl, null, Modifier.matchParentSize()
                        .blur(34.dp, edgeTreatment = androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded)
                        .graphicsLayer { alpha = .45f }, fallbackRes = opening.artworkRes, ContentScale.Crop, opening.source)
                MediaArtwork(if (tv && ready) details.artworkUrl else opening.artworkUrl, null, Modifier.matchParentSize(), fallbackRes = opening.artworkRes, ContentScale.Fit, opening.source, onAspectRatio = { ratio -> measured = ratio.coerceIn(0.5f, 2.0f) })
            }
            if (ready && !tv) Box(Modifier.graphicsLayer { alpha = metadataAlpha }) { aside() }
        }
    }) {
        if (cinematicPhone) {
            app.reelstack.ui.components.MobileCinematicDetails(opening, details, ready) {
                if (ready) Box(Modifier.graphicsLayer { alpha = metadataAlpha }) {
                    DetailAside(details, opening, visibleFacts, tv = false, centered = true)
                } else DetailTextSkeleton(Modifier.fillMaxWidth(.7f).padding(top = 18.dp))
            }
        } else if (!tv && usePoster) {
            MoviePosterSummary(
                title = opening.title,
                eyebrow = opening.eyebrow,
                subtitle = app.reelstack.ui.components.episodeLine(opening.season, opening.episode, opening.subtitle),
                artworkUrl = opening.artworkUrl,
                artworkRes = opening.artworkRes,
                source = opening.source,
            )
        } else if (!tv) {
            CinematicTitleHero(
                title = opening.title,
                eyebrow = opening.eyebrow,
                subtitle = app.reelstack.ui.components.episodeLine(details.season, details.episode, opening.subtitle),
                artworkUrl = if (ready) details.artworkUrl ?: opening.artworkUrl else opening.artworkUrl,
                artworkRes = opening.artworkRes,
                source = opening.source,
                portrait = mediaType == "Series",
            )
        }
        if (!ready) {
            Column(Modifier.fillMaxWidth().testTag("detail-loading").padding(top = 24.dp)
                .then(if (cinematicPhone) Modifier.padding(horizontal = 24.dp) else Modifier),
                verticalArrangement = Arrangement.spacedBy(24.dp)) {
                DetailTextSkeleton(Modifier.fillMaxWidth())
                DetailTextSkeleton(Modifier.fillMaxWidth())
            }
            return@DetailReadingLayout
        }
        // Null means "whatever the server would have picked". A choice here is carried into the
        // player, so what the page promises is what starts.
        Column(Modifier.fillMaxWidth().graphicsLayer { alpha = metadataAlpha }
            .then(if (cinematicPhone) Modifier.padding(horizontal = 24.dp) else Modifier)) {
        if (!tv && !cinematicPhone) aside()
        if (tv && !wideDetail) aside()
        if (!tv || !wideDetail) actions()
        if (!tv && mediaType == "Episode") synopsis()
        if (tv && !wideDetail) synopsis()
        if (isSeries) SeriesPlayNote(state.seriesBrowse, details.key)
        if (tv) app.reelstack.ui.components.TextActions(seerrActions.filterNot { it === requestAction }, Modifier.padding(top = 16.dp),
            focusFirst = requestAction == null && calendar == null && detailPlaybackTarget(state, details) == null)
        if (details.title != opening.title) {
            Text(details.title, style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 20.dp))
        }
        // A series is not one file, so it has no tracks and no version to pick. What it has is
        // seasons, and that is the whole point of the page.
        if (!isSeries && !tv) MediaTrackChoices(details, chosenAudio, chosenSubtitle, chosenVersion,
            { chosenAudio = it }, { chosenSubtitle = it }, { chosenVersion = it })
        // An episode gets the same list, opened on the season it belongs to. The rest of the
        // season is the thing a reader on an episode page actually wants next, and it is what
        // used to leave the lower half of a television screen empty.
        SeriesEpisodes(state.seriesBrowse, details.key, onSeason, onEpisodeClick)
        if (tv && wideDetail && mediaType != "Episode") synopsis()
        if (tv && !isSeries) MediaTrackChoices(details, chosenAudio, chosenSubtitle, chosenVersion,
            { chosenAudio = it }, { chosenSubtitle = it }, { chosenVersion = it })
        // TV has already shown these alongside its smaller poster.
        if (!tv && mediaType != "Episode") synopsis()
        details.statusTitle?.takeUnless { details.libraryAvailable && details.source in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY) }?.let { title ->
            Row(Modifier.fillMaxWidth().padding(top = 24.dp).testTag("title-status"), verticalAlignment = Alignment.Top) {
                Icon(if (details.libraryAvailable) app.reelstack.ui.components.SpoleIcons.Movie else app.reelstack.ui.components.SpoleIcons.Clock,
                    null, tint = Muted, modifier = Modifier.padding(top = 3.dp).size(20.dp))
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(if (discoverMedia?.seerrStatus != null) app.reelstack.localization.localizedSeerrStatus(discoverMedia.seerrStatus, discoverMedia.inLibrary, discoverMedia.requested) else title, color = Muted, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
                    details.statusDescription?.let { Text(it, color = Muted, fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 4.dp)) }
                }
            }
        }
        details.error?.let {
            Text(it, color = Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 12.dp))
        }
        if (!tv && canAsk) RequestIdentity(state, onSeerrAccount)
        // «Be om» lives in the bar at the bottom, like Play; the rest stay here as words.
        if (!tv) app.reelstack.ui.components.TextActions(seerrActions.filterNot { it.tag == "title-request" }, Modifier.padding(top = 18.dp))
        castBlock()
        relatedBlock()
        }
    }
    }
    // The reading column owns its space above Play. The dialog has already removed the system
    // navigation inset, so the action never sits under the gesture bar or over the synopsis.
    val askAction = seerrActions.firstOrNull { it.tag == "title-request" }
    if (detailPlaybackTarget(state, details) != null) {
        Surface(color = app.reelstack.ui.theme.Surface, modifier = Modifier.fillMaxWidth()
            .testTag("detail-playback-footer")) {
            Box(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                IntegratedPlaybackButton(state, details, Modifier.fillMaxWidth(),
                    chosenAudio, chosenSubtitle, chosenVersion, enabled = ready)
            }
        }
    } else if (askAction != null) {
        // A title you can ask for has its one action where Play sits on a title you own: always in
        // reach at the bottom, however far the page has been read.
        Surface(color = app.reelstack.ui.theme.Surface, modifier = Modifier.fillMaxWidth()
            .testTag("detail-request-bar")) {
            Box(Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) {
                Button(onClick = askAction.onClick, shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("title-request-footer")) {
                    Icon(askAction.icon, null, Modifier.size(20.dp))
                    Text(askAction.label, Modifier.padding(start = 8.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    }
}

/** «Trekkje tilbake …?» with Keep as the safe first choice; the remote starts there. */
@Composable
private fun WithdrawConfirm(title: String, onConfirm: () -> Unit, onKeep: () -> Unit) {
    val keep = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        repeat(40) {
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { keep.requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.flow_withdraw_title, title)) },
        text = { Text(stringResource(R.string.flow_withdraw_note), color = Muted) },
        confirmButton = {
            val confirmInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            TextButton(onClick = onConfirm, interactionSource = confirmInteraction, colors = ButtonDefaults.textButtonColors(contentColor = Warning),
                modifier = Modifier.heightIn(min = 48.dp).focusOutline(confirmInteraction, RoundedCornerShape(24.dp), glow = false)
                    .testTag("withdraw-confirm")) {
                Text(stringResource(R.string.flow_withdraw))
            }
        },
        dismissButton = {
            val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            TextButton(onClick = onKeep, interactionSource = interaction,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.heightIn(min = 48.dp).focusRequester(keep)
                    .focusOutline(interaction, RoundedCornerShape(24.dp), glow = false).testTag("withdraw-keep")) {
                Text(stringResource(R.string.flow_keep))
            }
        },
        containerColor = SurfaceRaised,
        shape = RoundedCornerShape(28.dp),
    )
}

@Composable
private fun MoviePosterSummary(
    title: String,
    eyebrow: String,
    subtitle: String,
    artworkUrl: String?,
    artworkRes: Int,
    source: ServiceKind?,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val spacious = app.reelstack.ui.layout.WindowLayoutPolicy(maxWidth.value, maxHeight.value).useSideBySideMedia
    val posterWidth = if (spacious) 164.dp else if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f) 96.dp else 132.dp
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 2.dp),
    ) {
        Surface(
            color = app.reelstack.ui.theme.Ink,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.width(posterWidth).height(posterWidth * 1.5f).testTag("detail-artwork"),
        ) {
            MediaArtwork(
                url = artworkUrl,
                fallbackRes = artworkRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                source = source,
                crossfadeDurationMillis = 0,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Column(Modifier.weight(1f).padding(start = if (spacious) 28.dp else 17.dp, top = 7.dp)) {
            DetailEyebrow(eyebrow, source)
            Text(
                title,
                color = Color.White,
                fontSize = if (spacious) 32.sp else 25.sp,
                lineHeight = if (spacious) 37.sp else 27.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 7.dp),
            )
        }
    }
}
}


@Composable
private fun SourceMark(kind: ServiceKind, modifier: Modifier = Modifier) {
    ServiceSymbol(kind, modifier)
}

/**
 * Says where this title came from and what it is right now — "Nyleg tilgjengeleg · Jellyfin",
 * "Bibliotek i Jellyfin", "I biblioteket ditt". The screens build that line for every sheet, and
 * both headers used to drop it and print the bare service name instead, so a title opened from
 * Kjem snart looked the same as one opened from Nedlastingar.
 */
@Composable
private fun DetailEyebrow(eyebrow: String, source: ServiceKind?, modifier: Modifier = Modifier) {
    if (source == ServiceKind.JELLYFIN || source == ServiceKind.EMBY) return
    val label = eyebrow.takeIf(String::isNotBlank) ?: source?.displayName ?: return
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        source?.let {
            SourceMark(it, Modifier.size(12.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(label, color = Muted, fontSize = 12.sp, lineHeight = 17.sp, maxLines = 2,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** Playback requires a real Jellyfin library ID; never guess one from a Seerr title. */
/**
 * Play, watched, favourite — one line.
 *
 * These were three stacked blocks: a full-width button, two chips spelling out what they did, and
 * a separate progress bar with its own percentage caption underneath. All three say the same thing
 * a resume button already says, so the progress went inside the button and the two states became
 * icons. An icon is enough when the shape is the label: a heart is a favourite everywhere.
 */
@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
private fun TitleActionRow(
    state: ReelstackUiState,
    details: ContentDetails,
    audioIndex: Int?,
    subtitleIndex: Int?,
    versionId: String?,
    onFavourite: (String, Boolean) -> Unit,
    onPlayed: (String, Boolean) -> Unit,
    onSeries: (() -> Unit)? = null,
    onOfflineDownload: (app.reelstack.data.model.LibraryMedia, Int?, Int?, String?, String) -> Unit = { _, _, _, _, _ -> },
    seriesFocus: FocusRequester? = null,
    includePlayback: Boolean = true,
    onCalendarFollow: (ContentDetails) -> Unit = {},
    /** Id of the advent calendar this series holds: its button comes first and takes the start focus. */
    calendarKey: String? = null,
    onOpenCalendar: (String) -> Unit = {},
    /** The group's primary action when it is not Play (Seerr's «Be om»): first in the row. */
    leading: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val television = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and
        android.content.res.Configuration.UI_MODE_TYPE_MASK) ==
        android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
    val connectedLibrary = details.source in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY) &&
        state.connections.any { it.kind == details.source && it.token.isNotBlank() } &&
        !details.mediaType.equals("Season", true)
    val libraryTarget = mediaActionTarget(state, details.key)
    val offlineAllowed = !television && !state.isKidMode && libraryTarget?.remoteId != null &&
        libraryTarget.source in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY)
    val series = details.mediaType.equals("Series", true)
    val seriesEpisodes = remember(state.seriesBrowse.openedFor, state.seriesBrowse.nextUp, state.seriesBrowse.currentEpisodes) {
        listOfNotNull(resumeTarget(state.seriesBrowse)) + state.seriesBrowse.currentEpisodes
    }.distinctBy { it.remoteId ?: it.id }.filter { it.remoteId != null }
    var chooseEpisode by remember(details.key) { mutableStateOf(false) }
    var seriesDownloadNotice by remember(details.key) { mutableStateOf<Int?>(null) }
    val preparingOffline = details.key in state.offlinePreparingDetailKeys
    val offlineNotice = state.offlineDownloadNotice.takeIf { state.offlineDownloadNoticeDetailKey == details.key }
    LaunchedEffect(seriesEpisodes.isNotEmpty(), state.seriesBrowse.loading) {
        if (seriesEpisodes.isNotEmpty()) seriesDownloadNotice = null
    }
    Column(modifier.fillMaxWidth()) {
        androidx.compose.foundation.layout.FlowRow(
            Modifier.fillMaxWidth().padding(top = if (television) 16.dp else 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // TV keeps Play with the other actions. Mobile pins Play outside this scrolling row.
            if (calendarKey != null) OpenCalendarButton(calendarKey, television, onOpenCalendar)
            if (includePlayback) IntegratedPlaybackButton(state, details,
                if (television) Modifier else Modifier.fillMaxWidth(), audioIndex, subtitleIndex, versionId,
                takeFocus = calendarKey == null)
            leading?.invoke()
            if (series && connectedLibrary && details.libraryAvailable && !libraryTarget?.remoteId.isNullOrBlank()) {
                TextButton(
                    onClick = { if (!details.updating) onPlayed(details.key, !details.played) },
                    enabled = !details.loading,
                    modifier = Modifier.heightIn(min = 52.dp).focusRing(ButtonDefaults.textShape)
                        .semantics { if (details.updating) disabled() }.testTag("detail-played"),
                ) {
                    Icon(if (details.played) app.reelstack.ui.components.SpoleIcons.Done else app.reelstack.ui.components.SpoleIcons.DoneCircle,
                        null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (details.played) R.string.library_series_played_unmark else R.string.library_series_played_mark))
                }
            }
            if (!state.isKidMode && details.tmdbId != null &&
                state.connections.any { it.kind == ServiceKind.SEERR && it.sessionCookie && it.userId.isNotBlank() } &&
                (details.mediaType?.lowercase() in setOf("movie", "series", "tv") ||
                    details.mediaType.equals("Episode", true) && details.source == ServiceKind.SEERR)) {
                val type = if (details.mediaType.equals("Movie", true)) "movie" else "tv"
                val key = "$type:${details.tmdbId}"
                val following = key !in state.calendarHidden && (state.upcoming.any {
                    it.tmdbId == details.tmdbId && (if (it.mediaType.equals("Movie", true)) "movie" else "tv") == type
                } ||
                    state.calendarUndated.any { it.key == key })
                TextButton(onClick = { onCalendarFollow(details) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.heightIn(min = 48.dp).focusRing(ButtonDefaults.textShape).testTag("detail-calendar-follow")) {
                    Icon(app.reelstack.ui.components.SpoleIcons.Calendar, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (following) R.string.calendar_unfollow else R.string.calendar_follow))
                }
            }
            details.trailerUrl?.let { trailer ->
                app.reelstack.ui.components.TrailerPreview(trailer, details.title)
            }
            if (connectedLibrary && !series) {
                IconAction(
                    icon = if (details.played) app.reelstack.ui.components.SpoleIcons.Done
                    else app.reelstack.ui.components.SpoleIcons.DoneCircle,
                    active = details.played,
                    description = stringResource(if (details.played) R.string.library_played_unmark else R.string.library_played_mark),
                    tag = "detail-played",
                    emphaticActive = true,
                    enabled = !details.updating,
                ) { onPlayed(details.key, !details.played) }
                IconAction(
                    icon = if (details.favourite) app.reelstack.ui.components.SpoleIcons.HeartFilled
                    else app.reelstack.ui.components.SpoleIcons.Heart,
                    active = details.favourite,
                    description = stringResource(
                        if (details.favourite) R.string.library_favourite_remove else R.string.library_favourite_add),
                    tag = "detail-favourite",
                    enabled = !details.updating,
                ) { onFavourite(details.key, !details.favourite) }
            }
            if (offlineAllowed && (series || details.mediaType.equals("Movie", true) ||
                    details.mediaType.equals("Episode", true) || details.mediaType.equals("Video", true))) {
                IconCommand(
                    icon = app.reelstack.ui.components.SpoleIcons.Download,
                    description = stringResource(R.string.offline_download),
                    tag = "detail-download",
                    enabled = !details.updating && !preparingOffline,
                    busy = preparingOffline,
                    busyDescription = stringResource(R.string.offline_preparing),
                ) {
                    if (series) {
                        seriesDownloadNotice = when {
                            state.seriesBrowse.loading -> R.string.offline_series_loading
                            seriesEpisodes.isEmpty() -> R.string.offline_series_empty
                            else -> null
                        }
                        if (seriesDownloadNotice == null) chooseEpisode = true
                    } else onOfflineDownload(libraryTarget, audioIndex, subtitleIndex, versionId, details.key)
                }
            }
            if (onSeries != null) {
                val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                TextButton(onClick = onSeries, interactionSource = interaction,
                    colors = ButtonDefaults.textButtonColors(contentColor = Muted),
                    modifier = Modifier.heightIn(min = 48.dp)
                        .then(seriesFocus?.let { Modifier.focusRequester(it) } ?: Modifier)
                        .focusOutline(interaction, ButtonDefaults.textShape, glow = false)
                        .testTag("episode-series-link")) {
                    Icon(app.reelstack.ui.components.SpoleIcons.Library, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.detail_series_action))
                }
            }
        }
        state.mediaActionError?.let {
            Text(it, color = Warning, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 8.dp))
        }
        when {
            preparingOffline -> Text(stringResource(R.string.offline_preparing), color = Muted,
                fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 8.dp).testTag("detail-download-status"))
            seriesDownloadNotice != null -> Text(stringResource(seriesDownloadNotice!!), color = Muted,
                fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 8.dp).testTag("detail-download-status"))
            offlineNotice != null -> Text(offlineNotice, color = Warning,
                fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 8.dp).testTag("detail-download-status"))
        }
    }
    if (chooseEpisode) OfflineEpisodePicker(
        episodes = seriesEpisodes,
        nextEpisode = resumeTarget(state.seriesBrowse),
        onChoose = { episode ->
            chooseEpisode = false
            onOfflineDownload(episode, null, null, null, details.key)
        },
        onDismiss = { chooseEpisode = false },
    )
}

/** Series are collections, not files. Make the reader choose one concrete episode before queuing. */
@Composable
private fun OfflineEpisodePicker(
    episodes: List<app.reelstack.data.model.LibraryMedia>,
    nextEpisode: app.reelstack.data.model.LibraryMedia?,
    onChoose: (app.reelstack.data.model.LibraryMedia) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.offline_choose_episode_title)) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(stringResource(R.string.offline_choose_episode_note), color = Muted,
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
                episodes.forEach { episode ->
                    val isNext = episode.id == nextEpisode?.id
                    TextButton(
                        onClick = { onChoose(episode) },
                        modifier = Modifier.fillMaxWidth().testTag("detail-download-${episode.id}"),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Text(
                                if (isNext) stringResource(R.string.offline_choose_next)
                                else app.reelstack.ui.components.episodeLine(episode.season, episode.episode, ""),
                                textAlign = TextAlign.Start,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            // The number is the line above; only a real name goes here, never «TBA».
                            val name = if (episode.episode != null) app.reelstack.ui.components.episodeTitle(episode.subtitle, episode.episode)
                                else app.reelstack.ui.components.withoutPlaceholders(episode.subtitle).ifBlank { episode.title }
                            if (name.isNotBlank()) Text(name, color = Muted, style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.offline_choose_close)) } },
    )
}

/** A round, wordless switch. The shape carries the meaning; the label is for the screen reader. */
@Composable
private fun IconAction(icon: androidx.compose.ui.graphics.vector.ImageVector, active: Boolean,
    description: String, tag: String, emphaticActive: Boolean = false, enabled: Boolean = true,
    onClick: () -> Unit) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val background = when {
        // «Sett» is a light disc, not the accent: beside «Spel av» it was a second accent button that plays nothing.
        active && emphaticActive -> MaterialTheme.colorScheme.onSurface
        active -> MaterialTheme.colorScheme.onSurface.copy(alpha = .18f)
        else -> SurfaceRaised
    }
    val tint = when {
        active && emphaticActive -> Ink
        active -> MaterialTheme.colorScheme.onSurface
        else -> Muted
    }
    Box(
        Modifier.size(52.dp).clip(CircleShape)
            .background(background)
            // The outlined idle state and the filled, high-contrast completed state make Sett
            // and Usett legible at a glance; the favourite keeps its quieter treatment.
            .then(if (emphaticActive && !active) Modifier.border(1.dp, Muted.copy(alpha = .7f), CircleShape) else Modifier)
            .focusOutline(interaction, CircleShape)
            .toggleable(
                value = active,
                enabled = enabled,
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = androidx.compose.ui.semantics.Role.Checkbox,
                onValueChange = { onClick() },
            )
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, Modifier.size(23.dp), tint = tint)
    }
}

/** A one-shot action in the same quiet circular language as favourite and watched. */
@Composable
private fun IconCommand(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tag: String,
    enabled: Boolean = true,
    busy: Boolean = false,
    busyDescription: String? = null,
    onClick: () -> Unit,
) {
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(SurfaceRaised)
            .focusOutline(interaction, CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = androidx.compose.foundation.LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp).testTag("$tag-progress")
                    .semantics { contentDescription = busyDescription ?: description },
                color = MaterialTheme.colorScheme.onSurface,
                strokeWidth = 2.dp,
            )
        } else {
            Icon(icon, description, Modifier.size(23.dp), tint = if (enabled) MaterialTheme.colorScheme.onSurface else Muted)
        }
    }
}

/** The page's one start-focus path: on a television the primary action takes focus once the page is laid out. */
@Composable
private fun StartFocus(key: Any, television: Boolean, target: FocusRequester) {
    val inputMode = androidx.compose.ui.platform.LocalInputModeManager.current
    LaunchedEffect(key, television) {
        if (television) {
            inputMode.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard)
            androidx.compose.runtime.withFrameNanos { }
            target.requestFocus()
        }
    }
}

/** The primary action of a series that is an advent calendar; on a television it also takes the start focus. */
@Composable
private fun OpenCalendarButton(key: String, television: Boolean, onOpen: (String) -> Unit) {
    val focus = remember(key) { FocusRequester() }
    StartFocus(key, television, focus)
    val shape = RoundedCornerShape(14.dp)
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Button(onClick = { onOpen(key) }, interactionSource = interaction,
        modifier = (if (television) Modifier.widthIn(min = 220.dp, max = 420.dp) else Modifier.fillMaxWidth())
            .heightIn(min = 52.dp).focusRequester(focus).focusOutline(interaction, shape)
            .testTag("open-julekalender"),
        shape = shape) {
        Text(stringResource(R.string.julekalender_open), maxLines = if (television) 1 else Int.MAX_VALUE,
            overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun IntegratedPlaybackButton(state: ReelstackUiState, details: ContentDetails,
    modifier: Modifier = Modifier, audioIndex: Int? = null, subtitleIndex: Int? = null,
    versionId: String? = null, enabled: Boolean = true, takeFocus: Boolean = true) {
    val (source, itemId) = detailPlaybackTarget(state, details) ?: return
    // A series is not playable, but the episode you are in the middle of is — and that is what
    // pressing Play on a series page has always meant. The button waits for the episode list
    // rather than handing the reader over to the player's own browser to start again from zero.
    val series = details.mediaType.equals("Series", true) || details.mediaType.equals("Season", true)
    val nextEpisode = state.seriesBrowse.takeIf { it.openedFor == details.key }?.let(::resumeTarget)
    val context = LocalContext.current
    val television = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and android.content.res.Configuration.UI_MODE_TYPE_MASK) ==
        android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
    val playFocus = remember(details.key) { FocusRequester() }
    if (takeFocus) StartFocus(details.key, television, playFocus)
    val shape = RoundedCornerShape(14.dp)
    val playInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val progress = if (series) nextEpisode?.takeUnless { it.played }?.progress?.coerceIn(0f, 1f) ?: 0f
        else details.progress?.coerceIn(0f, 1f) ?: 0f
    val label = when {
        // The numbers, not the episode's name: the name is right there in the list underneath,
        // and a button that grows with the title is a button that moves every time you open one.
        series -> listOfNotNull(
            stringResource(if (progress > 0) R.string.tv_resume else R.string.player_play),
            nextEpisode?.let { app.reelstack.ui.components.episodeLine(it.season, it.episode, "") },
        ).joinToString(" · ")
        progress > 0 -> listOfNotNull(
            stringResource(R.string.tv_resume),
            details.remainingMinutes?.let { stringResource(R.string.detail_minutes_left, it) },
        ).joinToString(" · ")
        else -> stringResource(R.string.player_play)
    }
    Box(modifier.clip(shape)) {
        Button(
            onClick = { app.reelstack.player.JellyfinPlayerActivity.open(context, itemId, audioIndex, subtitleIndex, versionId, source) },
            enabled = enabled,
            interactionSource = playInteraction,
            modifier = (if (television) Modifier.widthIn(min = 220.dp, max = 420.dp) else Modifier.fillMaxWidth())
                .heightIn(min = 52.dp).focusRequester(playFocus).focusOutline(playInteraction, shape)
                // Named on the node that takes focus. The label lives in a child Text, and the
                // progress overlay drawn on top of the button is a sibling of it — which left the
                // focused node itself with nothing for a screen reader to read out.
                .semantics(mergeDescendants = true) { contentDescription = label; role = Role.Button }
                .testTag("play-in-spole"),
            shape = shape,
        ) {
            Icon(app.reelstack.ui.components.SpoleIcons.Play, null, Modifier.size(20.dp))
            Text(label, Modifier.padding(start = 8.dp),
                maxLines = if (television) 1 else Int.MAX_VALUE, overflow = TextOverflow.Ellipsis)
        }
        // How far in you are, on the control that acts on it. A bar of its own with a percentage
        // caption said the same thing twice, in the loudest place on the page.
        if (progress > 0) Box(
            Modifier.matchParentSize(),
            contentAlignment = Alignment.BottomStart,
        ) {
            // A track under the whole width and a darker fill up to where you are. Without the
            // track the fill reads as a shadow under the button rather than a measurement.
            Box(Modifier.fillMaxWidth().height(6.dp).background(Ink.copy(alpha = .16f)))
            Box(Modifier.fillMaxWidth(progress).height(6.dp).background(Ink.copy(alpha = .55f)))
        }
    }
}

/** The fixed mobile action and the player use the same concrete, authenticated media target. */
internal fun detailPlaybackTarget(state: ReelstackUiState, details: ContentDetails): Pair<ServiceKind, String>? {
    val source = details.source?.takeIf { it in setOf(ServiceKind.JELLYFIN, ServiceKind.EMBY) } ?: return null
    if (state.connections.none { it.kind == source && it.token.isNotBlank() }) return null
    val key = details.remoteId?.takeIf(String::isNotBlank) ?: details.key
        .removePrefix("${source.name.lowercase(java.util.Locale.ROOT)}-")
        .takeIf { it.isNotBlank() && it != details.key } ?: return null
    val series = details.mediaType.equals("Series", true) || details.mediaType.equals("Season", true)
    val itemId = if (series) state.seriesBrowse.takeIf { it.openedFor == details.key }
        ?.let(::resumeTarget)?.remoteId ?: return null else key
    return source to itemId
}

/**
 * Which language, which subtitles, which file.
 *
 * The question a household asks before pressing play, and until now the only way to answer it was
 * to start the film and open the player's own menus. The server's own stream index travels with the
 * choice, so picking Norwegian here is the track that actually starts.
 */
@Composable
private fun MediaTrackChoices(
    details: ContentDetails,
    audio: Int?,
    subtitle: Int?,
    version: String?,
    onAudio: (Int?) -> Unit,
    onSubtitle: (Int?) -> Unit,
    onVersion: (String) -> Unit,
) {
    if (details.audioTracks.isEmpty() && details.subtitleTracks.isEmpty() && details.versions.isEmpty()) return
    val selectedAudio = audio ?: details.audioTracks.firstOrNull { it.isDefault }?.index ?: details.audioTracks.firstOrNull()?.index
    val preferences = app.reelstack.ui.theme.LocalPersonalization.current
    val selectedSubtitle = subtitle ?: app.reelstack.data.model.preferredSubtitleIndex(details.subtitleTracks,
        preferences.preferredSubtitleLanguage, preferences.fallbackSubtitleLanguage)
    Column(Modifier.fillMaxWidth().padding(top = 16.dp).testTag("detail-tracks"),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // One track is a fact, not a choice: a single highlighted chip looks like something to
        // press and does nothing when pressed.
        if (details.audioTracks.size == 1) TrackFact(
            stringResource(R.string.player_audio_tracks), details.audioTracks.single().let {
                app.reelstack.data.model.readableTrackLabel(it.label, it.languageCode ?: it.language)
            })
        else if (details.audioTracks.size > 1) TrackChooser(
            label = stringResource(R.string.player_audio_tracks),
            tag = "audio",
            options = details.audioTracks.map { it.index to app.reelstack.data.model.readableTrackLabel(it.label, it.languageCode ?: it.language) },
            selected = selectedAudio,
            onSelect = onAudio,
        )
        if (details.subtitleTracks.isNotEmpty()) TrackChooser(
            label = stringResource(R.string.player_subtitles),
            tag = "subtitle",
            options = listOf(-1 to stringResource(R.string.player_off)) +
                details.subtitleTracks.map { it.index to app.reelstack.data.model.readableTrackLabel(it.label, it.languageCode ?: it.language) },
            selected = selectedSubtitle,
            onSelect = onSubtitle,
        )
        // More than one file means a real choice, and it was listed but not offered: the page
        // named both cuts and then started whichever one the server felt like.
        if (details.versions.size > 1) VersionChooser(details.versions, version, onVersion)
    }
}

/** Same one-line shape as the track choosers, keyed on the media source id playback needs. */
@Composable
private fun VersionChooser(versions: List<app.reelstack.data.model.MediaVersion>, selected: String?, onSelect: (String) -> Unit) {
    val order = versions.map { it.id }
    val index = order.indexOf(selected).takeIf { it >= 0 } ?: 0
    TrackChooser(
        label = stringResource(R.string.detail_version),
        tag = "version",
        options = versions.mapIndexed { position, version -> position to version.name },
        selected = index,
    ) { position -> versions.getOrNull(position)?.id?.let(onSelect) }
}

/** A stated value rather than an offered one: label, then what the file actually has. */
@Composable
private fun TrackFact(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Muted,
            modifier = Modifier.padding(end = 10.dp, top = 2.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/**
 * One line: what is chosen, and one way to change it.
 *
 * A well-subtitled film carries forty languages. Laying them out as chips filled two rows with
 * plates nobody reads, buried the synopsis under them and gave a remote forty stops to pass
 * through — and five plus a "39 more" chip was still two rows. The answer to "what language is
 * this in" is one value, so the line states that value and keeps the other thirty-nine behind the
 * one control that asks for them.
 */
@Composable
private fun TrackChooser(label: String, tag: String, options: List<Pair<Int, String>>, selected: Int?,
    onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.first == selected } ?: options.first()
    app.reelstack.ui.components.OpenMenuAction(onClick = { open = true },
        modifier = Modifier.fillMaxWidth().testTag("detail-$tag-open")) {
        Icon(when (tag) {
            "audio" -> app.reelstack.ui.components.SpoleIcons.Sound
            "subtitle" -> app.reelstack.ui.components.SpoleIcons.Subtitles
            else -> app.reelstack.ui.components.SpoleIcons.Movie
        }, null, Modifier.size(24.dp), tint = Muted)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Muted)
            Text(current.second, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface)
        }
        Icon(app.reelstack.ui.components.SpoleIcons.ChevronDown, null, Modifier.size(20.dp), tint = Muted)
    }
    if (open) app.reelstack.ui.components.SpoleChoiceDialog(
        onDismiss = { open = false },
        title = label,
        content = {
            LazyColumn {
                items(options) { (index, name) ->
                    app.reelstack.ui.components.SpoleChoiceRow(name, index == current.first,
                        checkmark = true,
                        onClick = { onSelect(index); open = false },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("detail-$tag-$index"),
                    )
                }
            }
        },
    )
}


/** Default port per service, matching the addresses documented in the README. */
private fun exampleAddress(kind: ServiceKind): String = when (kind) {
    ServiceKind.JELLYFIN, ServiceKind.EMBY -> "http://192.168.1.20:8096"
    ServiceKind.SEERR -> "http://192.168.1.20:5055"
}

/**
 * The address step is where people who did not set up the stack themselves get stuck, so it
 * shows a working example and says where to find the real one.
 */
@Composable
private fun AddressExamples(kind: ServiceKind, enabled: Boolean, onUse: (String) -> Unit) {
    val example = exampleAddress(kind)
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(stringResource(R.string.login_example_title), color = Muted, fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold)
        Surface(
            onClick = { onUse(example) },
            enabled = enabled,
            interactionSource = interaction,
            color = SurfaceRaised,
            contentColor = PrimarySoft,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.padding(top = 8.dp).focusOutline(interaction, RoundedCornerShape(12.dp)).testTag("address-example"),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(example, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
                Text(stringResource(R.string.login_example_use), color = Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }
        Text(
            stringResource(R.string.login_example_detail, kind.displayName),
            color = Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 10.dp),
        )
    }
}

@Composable
internal fun CinematicTitleHero(
    title: String,
    eyebrow: String,
    subtitle: String,
    artworkUrl: String?,
    artworkRes: Int,
    source: ServiceKind?,
    portrait: Boolean,
) {
    // Frame geometry comes from media metadata and window width, never decoded image size.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val spacious = app.reelstack.ui.layout.WindowLayoutPolicy(maxWidth.value, maxHeight.value).useSideBySideMedia
        val artwork: @Composable () -> Unit = {
            MediaArtwork(
                url = artworkUrl, fallbackRes = artworkRes, contentDescription = null,
                contentScale = if (portrait) ContentScale.Fit else ContentScale.Crop,
                source = source, crossfadeDurationMillis = 0,
                modifier = Modifier
                    .then(if (portrait) Modifier.width(if (spacious) 142.dp else 104.dp)
                        else if (spacious) Modifier.width(304.dp) else Modifier.fillMaxWidth())
                    .then(if (!portrait && !spacious) Modifier.height(minOf(maxWidth * 9f / 16f, 180.dp))
                        else Modifier.aspectRatio(if (portrait) 2f / 3f else 16f / 9f))
                    .clip(RoundedCornerShape(14.dp)).background(Ink).testTag("episode-detail-artwork"),
            )
        }
        val summary: @Composable () -> Unit = {
            DetailEyebrow(eyebrow, source)
            Text(title, color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 6.dp))
            if (subtitle.isNotBlank()) Text(subtitle, color = Muted, fontSize = 14.sp, lineHeight = 20.sp,
                modifier = Modifier.padding(top = 6.dp))
        }
        if (spacious || portrait) {
            Row(Modifier.testTag("tablet-episode-summary"), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                artwork()
                Column(Modifier.weight(1f)) { summary() }
            }
        } else {
            Column {
                artwork()
                Column(Modifier.padding(top = 16.dp)) { summary() }
            }
        }
    }
}

@Composable
private fun DetailPill(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 12.sp, lineHeight = 17.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SurfaceRaised)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    )
}



@Composable
internal fun ConnectionEditorSheet(
    draft: ConnectionDraft,
    configured: Boolean,
    onDismiss: () -> Unit,
    onNameChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onUserIdChange: (String) -> Unit,
    onAuthModeChange: (ConnectionAuthMode) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTestAndSave: () -> Unit,
    onRemove: () -> Unit,
    onCompanionLoginChange: (Boolean, String) -> Unit = { _, _ -> },
    onAlternateUrlChange: (String) -> Unit = {},
    setupLink: String? = null,
    discovered: List<app.reelstack.data.network.DiscoveredServer> = emptyList(),
    onPickServer: (app.reelstack.data.network.DiscoveredServer) -> Unit = {},
    onConfirmAddress: ((() -> Unit)?) -> Unit = { it?.invoke() },
    onPickUser: (app.reelstack.data.network.PublicUser) -> Unit = {},
) {
    val shareContext = LocalContext.current
    val invalidAddressMessage = stringResource(R.string.error_enter_valid_url)
    var reauthenticating by rememberSaveable(draft.kind) { mutableStateOf(false) }
    var credentialsStep by rememberSaveable(draft.kind) { mutableStateOf(configured) }
    var advanced by rememberSaveable(draft.kind) { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var addressError by remember { mutableStateOf<String?>(null) }
    var confirmSignOut by remember { mutableStateOf(false) }
    val television = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and
        android.content.res.Configuration.UI_MODE_TYPE_MASK) == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
    val continueInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focus = LocalFocusManager.current
    val firstServerFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val stepTwoFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val passwordFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    var touched by remember { mutableStateOf(false) }
    val mediaServer = draft.kind == ServiceKind.JELLYFIN || draft.kind == ServiceKind.EMBY
    val nextStep: () -> Unit = {
        runCatching { EndpointValidator.normalizeBaseUrl(draft.url) }
            .onSuccess { normalized ->
                addressError = null
                if (mediaServer) {
                    // A bare LAN address ("192.168.1.20") is left as typed: the view model tries
                    // the usual ports over HTTP before HTTPS. Anything else is settled here and
                    // only checked for being the right kind of server.
                    val bareLocal = !draft.url.contains("://") &&
                        app.reelstack.data.network.serverAddressCandidates(draft.url).firstOrNull()?.startsWith("http://") == true
                    if (!bareLocal) onUrlChange(normalized)
                    onConfirmAddress { credentialsStep = true }
                } else {
                    onUrlChange(normalized)
                    if (television && !configured && draft.kind == ServiceKind.SEERR) onAuthModeChange(ConnectionAuthMode.QUICK_CONNECT)
                    credentialsStep = true
                }
            }
            .onFailure { addressError = it.readableMessage(shareContext) ?: invalidAddressMessage }
    }
    // A server picked from the network has nothing left to confirm in the address step.
    LaunchedEffect(draft.addressResolved, draft.url) {
        if (draft.addressResolved && !configured && mediaServer) credentialsStep = true
    }
    // The remote must land somewhere on every step. Dropping focus here used to leave the
    // second step looking dead until something happened to be pressed.
    LaunchedEffect(credentialsStep, reauthenticating, discovered.isNotEmpty()) {
        if (!television || (configured && !reauthenticating)) return@LaunchedEffect
        androidx.compose.runtime.withFrameNanos { }
        // Without a server to offer, the toolbar keeps the first focus it already takes on remote
        // entry; one press down reaches the address field without the cursor running behind it.
        runCatching {
            if (credentialsStep) stepTwoFocus.requestFocus()
            else if (!touched && discovered.isNotEmpty()) firstServerFocus.requestFocus()
        }
    }
    Column(Modifier.fillMaxSize().onPreviewKeyEvent {
        if (it.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) touched = true
        false
    }) {
        SheetToolbar(if (configured) draft.kind.displayName else stringResource(R.string.login_service, draft.kind.displayName), stringResource(R.string.action_close), onDismiss)
    Column(
        Modifier.weight(1f).testTag("connection-scroll").verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
    ) {
        if (configured && !reauthenticating) {
            val isAccount = draft.kind == ServiceKind.JELLYFIN || draft.kind == ServiceKind.EMBY || draft.kind == ServiceKind.SEERR
            val stateText = stringResource(if (isAccount) R.string.account_signed_in else R.string.account_connected, draft.kind.displayName)
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    color = Success.copy(alpha = .12f),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Success.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier.size(38.dp).clip(CircleShape).background(Success.copy(alpha = .18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(app.reelstack.ui.components.SpoleIcons.DoneCircle, null, tint = Success, modifier = Modifier.size(22.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(stateText, color = Success, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
                            Text(draft.url, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp, lineHeight = 18.sp,
                                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SpoleSecondaryButton(
                        onClick = { credentialsStep = false; reauthenticating = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.account_edit))
                    }
                    Button(
                        onClick = { confirmSignOut = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).focusRing(RoundedCornerShape(14.dp)),
                    ) {
                        Text(stringResource(R.string.account_sign_out), fontWeight = FontWeight.SemiBold)
                    }
                }

                if (confirmSignOut) {
                    SignOutConfirmation(draft.kind, { confirmSignOut = false }, { confirmSignOut = false; onRemove() })
                }
            }
            return@Column
        }

        if (setupLink != null && configured) {
            val shareTitle = stringResource(R.string.setup_share_chooser)
            val shareUnavailable = stringResource(R.string.setup_share_unavailable)
            val clipLabel = stringResource(R.string.setup_clip_label)
            val linkCopied = stringResource(R.string.setup_link_copied)
            SpoleSecondaryButton(onClick = {
                runCatching {
                    shareContext.startActivity(android.content.Intent.createChooser(android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_TEXT, setupLink)
                    }, shareTitle))
                }.onFailure {
                    android.widget.Toast.makeText(shareContext, shareUnavailable, android.widget.Toast.LENGTH_LONG).show()
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.setup_share_with_user)) }
            SpoleSecondaryButton(onClick = {
                shareContext.getSystemService(android.content.ClipboardManager::class.java)
                    .setPrimaryClip(android.content.ClipData.newPlainText(clipLabel, setupLink))
                android.widget.Toast.makeText(shareContext, linkCopied, android.widget.Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.setup_copy_link)) }
            Text(stringResource(R.string.setup_share_note), style = MaterialTheme.typography.bodySmall)
        }

        Column {
        Text(stringResource(if (credentialsStep) R.string.login_step_credentials else R.string.login_step_address),
            color = Muted, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 1.4.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 12.dp))
        Spacer(Modifier.height(10.dp))
        if (!credentialsStep) {
            if (!configured && discovered.isNotEmpty()) {
                Text(stringResource(R.string.login_found_on_network), color = Muted, fontSize = 13.sp, lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 20.dp)) {
                    discovered.forEachIndexed { index, server ->
                        app.reelstack.ui.components.DiscoveredServerCard(server, { onPickServer(server) },
                            if (index == 0) Modifier.focusRequester(firstServerFocus) else Modifier)
                    }
                }
            }
            val shownError = addressError ?: draft.error
            // On a television the remote walks across this field on its way to the button; the
            // keyboard opens when OK is pressed, not every time focus passes by (RemoteTextField).
            app.reelstack.ui.components.RemoteTextField(
                value = draft.url, onValueChange = { addressError = null; onUrlChange(it) },
                television = television, imeAction = ImeAction.Next,
                modifier = Modifier.fillMaxWidth().testTag("connection-url"),
                label = stringResource(R.string.login_address), placeholder = exampleAddress(draft.kind),
                supportingText = shownError ?: stringResource(if (mediaServer) R.string.setup_manual_note else R.string.login_address_detail),
                isError = shownError != null,
                keyboardType = KeyboardType.Uri, capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.None,
                autoCorrect = false, shape = RoundedCornerShape(14.dp), colors = connectionFieldColors(),
                onImeAction = { nextStep() },
            )
            // Material hides the placeholder until the field has focus, so the example that
            // people actually need has to live outside the field. Tapping it fills the field.
            // Media servers are found on the network instead: a made-up LAN address that fills
            // the field is a stop the remote has to pass, and it leads nowhere.
            if (mediaServer) Text(stringResource(R.string.login_example_detail, draft.kind.displayName),
                color = Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 10.dp))
            else AddressExamples(draft.kind, enabled = !draft.saving) { addressError = null; onUrlChange(it) }
            // Never disabled: a disabled button cannot take focus, and the remote would skip past
            // the one control it is looking for. An empty address is answered with a message.
            Button(onClick = nextStep, interactionSource = continueInteraction,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp).heightIn(min = 54.dp)
                    .focusOutline(continueInteraction, RoundedCornerShape(14.dp)).testTag("connection-continue")) {
                if (draft.resolvingAddress) CircularProgressIndicator(color = Ink, strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp).padding(end = 0.dp))
                Text(stringResource(if (draft.resolvingAddress) R.string.setup_resolving else R.string.login_continue),
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = if (draft.resolvingAddress) 10.dp else 0.dp))
            }
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(draft.url, color = Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f),
                maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            ConnectionTextAction(stringResource(R.string.account_edit), { credentialsStep = false }, enabled = !draft.saving)
        }
        if (draft.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.SEERR) ||
            (draft.kind == ServiceKind.EMBY && (advanced || draft.authMode == ConnectionAuthMode.API_KEY))) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                listOfNotNull(
                    (ConnectionAuthMode.QUICK_CONNECT to "Quick Connect").takeIf { draft.kind != ServiceKind.EMBY },
                    ConnectionAuthMode.ACCOUNT to stringResource(if (draft.kind == ServiceKind.SEERR) R.string.login_jellyfin_account else R.string.login_username),
                    (ConnectionAuthMode.API_KEY to stringResource(R.string.account_api_key)).takeIf { advanced || draft.authMode == ConnectionAuthMode.API_KEY },
                ).forEach { (mode, label) ->
                    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    FilterChip(selected = draft.authMode == mode, onClick = { onAuthModeChange(mode) },
                        interactionSource = interaction,
                        modifier = Modifier.heightIn(min = 48.dp).focusOutline(interaction, RoundedCornerShape(10.dp)),
                        enabled = !draft.saving, label = { Text(label, fontSize = 12.sp, lineHeight = 17.sp) },
                        shape = RoundedCornerShape(10.dp), border = null, colors = connectionChipColors())
                }
            }
        }
        val supportsJellyfinLogin = draft.kind == ServiceKind.JELLYFIN || draft.kind == ServiceKind.SEERR
        val usesAccount = (supportsJellyfinLogin || draft.kind == ServiceKind.EMBY) && draft.authMode == ConnectionAuthMode.ACCOUNT
        val usesQuickConnect = supportsJellyfinLogin && draft.authMode == ConnectionAuthMode.QUICK_CONNECT
        if (usesQuickConnect) QuickConnectPanel(draft)
        if (usesAccount) {
            if (draft.loginUsers.isNotEmpty()) Box(Modifier.padding(top = 12.dp)) {
                LoginUserChoices(draft, onPickUser = { user ->
                    onPickUser(user)
                    if (user.hasPassword) runCatching { passwordFocus.requestFocus() }
                }, firstFocus = stepTwoFocus)
            }
            app.reelstack.ui.components.RemoteTextField(
                value = draft.username, onValueChange = onUsernameChange,
                television = television, imeAction = ImeAction.Next,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                label = stringResource(R.string.login_username), enabled = !draft.saving,
                shape = RoundedCornerShape(14.dp), colors = connectionFieldColors(),
                onImeAction = { focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) },
            )
            OutlinedTextField(
                value = draft.password, onValueChange = onPasswordChange,
                label = { Text(stringResource(R.string.login_password)) }, supportingText = { Text(stringResource(R.string.login_empty_password)) },
                enabled = !draft.saving, singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(if (showPassword) app.reelstack.ui.components.SpoleIcons.EyeOff else app.reelstack.ui.components.SpoleIcons.Eye,
                            stringResource(if (showPassword) R.string.login_hide_password else R.string.login_show_password))
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (!draft.saving && draft.username.isNotBlank()) { focus.clearFocus(); onTestAndSave() }
                }),
                shape = RoundedCornerShape(14.dp), colors = connectionFieldColors(),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).focusRequester(passwordFocus),
            )
            Text(if (draft.kind == ServiceKind.SEERR) stringResource(R.string.login_seerr_account_hint)
                else stringResource(R.string.login_local_account_hint, draft.kind.displayName),
                color = Muted, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 8.dp))
            if (supportsJellyfinLogin) {
                val otherName = if (draft.kind == ServiceKind.SEERR) "Jellyfin" else "Seerr"
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                        .focusRing(RoundedCornerShape(14.dp))
                        .then(Modifier.clip(RoundedCornerShape(14.dp)).background(SurfaceRaised))
                        .then(Modifier.toggleableLogin(!draft.saving, draft.alsoConnect) { onCompanionLoginChange(it, draft.companionUrl) })
                        .padding(horizontal = 12.dp, vertical = 6.dp)) {
                    androidx.compose.material3.Checkbox(checked = draft.alsoConnect, onCheckedChange = null, enabled = !draft.saving)
                    Text(stringResource(R.string.account_also, otherName), color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(start = 10.dp))
                }
                if (draft.alsoConnect) {
                    OutlinedTextField(value = draft.companionUrl,
                        onValueChange = { onCompanionLoginChange(true, it) }, label = { Text(stringResource(R.string.account_address_for, otherName)) },
                        enabled = !draft.saving, singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Uri,
                        ),
                        shape = RoundedCornerShape(14.dp), colors = connectionFieldColors(),
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
                    Text(stringResource(R.string.account_companion_consent),
                        color = Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 8.dp))
                    if (runCatching { EndpointValidator.isCleartext(draft.companionUrl) }.getOrDefault(false)) {
                        Text(stringResource(R.string.account_http_warning), color = Warning, fontSize = 12.sp, lineHeight = 17.sp)
                    }
                }
            }
        }
        if (!usesAccount && !usesQuickConnect) {
            OutlinedTextField(
                value = draft.token, onValueChange = onTokenChange,
                label = { Text(stringResource(R.string.account_token)) },
                enabled = !draft.saving, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (!draft.saving && draft.token.isNotBlank()) { focus.clearFocus(); onTestAndSave() }
                }),
                shape = RoundedCornerShape(14.dp), colors = connectionFieldColors(),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            )
            Text(stringResource(when (draft.kind) {
                ServiceKind.SEERR -> R.string.account_seerr_key_hint
                else -> R.string.account_media_key_hint
            }), color = Muted, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 10.dp))
        }
        ConnectionTextAction(stringResource(if (advanced) R.string.account_advanced_hide else R.string.account_advanced),
            { advanced = !advanced }, enabled = !draft.saving)
        if (advanced) {
            OutlinedTextField(value = draft.name, onValueChange = onNameChange,
                label = { Text(stringResource(R.string.account_connection_name)) }, singleLine = true, enabled = !draft.saving,
                shape = RoundedCornerShape(14.dp), colors = connectionFieldColors(), modifier = Modifier.fillMaxWidth())
            if (!usesAccount && !usesQuickConnect && (draft.kind == ServiceKind.JELLYFIN || draft.kind == ServiceKind.EMBY)) {
                OutlinedTextField(value = draft.userId, onValueChange = onUserIdChange,
                    label = { Text(stringResource(R.string.account_profile_id)) }, singleLine = true, enabled = !draft.saving,
                    supportingText = { Text(stringResource(R.string.account_profile_hint)) },
                    shape = RoundedCornerShape(14.dp), colors = connectionFieldColors(),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
            }
            // The same server usually has two ways in: the LAN address at home and a proxy from
            // outside. The token belongs to the server, so one sign-in covers both.
            OutlinedTextField(
                value = draft.alternateUrl, onValueChange = onAlternateUrlChange,
                label = { Text(stringResource(R.string.account_alternate)) }, singleLine = true, enabled = !draft.saving,
                placeholder = { Text(stringResource(R.string.server_address_example)) },
                supportingText = {
                    Text(stringResource(R.string.account_alternate_hint))
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.None,
                    autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done,
                ),
                shape = RoundedCornerShape(14.dp), colors = connectionFieldColors(),
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp).testTag("connection-alternate-url"),
            )
        }
        draft.warning?.let { MessageCard(it, warning = true) }
        draft.error?.let { MessageCard(it, warning = false) }
        if (!television) ConnectionSubmit(draft) { focus.clearFocus(); onTestAndSave() }
        if (draft.saving) {
            ConnectionTextAction(stringResource(R.string.account_cancel), onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        }
    }
    if (television && credentialsStep && (!configured || reauthenticating)) {
        val accountStep = draft.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.SEERR, ServiceKind.EMBY) &&
            draft.authMode == ConnectionAuthMode.ACCOUNT
        Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(horizontal = 24.dp, vertical = 12.dp)) {
            // With names to pick from, the first name takes the remote; otherwise the action does.
            // A text field is never the landing spot: its cursor runs with no keyboard in view.
            ConnectionSubmit(draft, if (accountStep && draft.loginUsers.isNotEmpty()) Modifier
                else Modifier.focusRequester(stepTwoFocus)) { onTestAndSave() }
        }
    }
    }
}

@Composable
private fun ConnectionSubmit(draft: ConnectionDraft, modifier: Modifier = Modifier, onSubmit: () -> Unit) {
    val usesQuickConnect = draft.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.SEERR) && draft.authMode == ConnectionAuthMode.QUICK_CONNECT
    val usesAccount = draft.kind in setOf(ServiceKind.JELLYFIN, ServiceKind.SEERR, ServiceKind.EMBY) && draft.authMode == ConnectionAuthMode.ACCOUNT
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        Button(
            onClick = { onSubmit() },
            interactionSource = interaction,
            // Only a request in flight disables it. An empty user name or token is answered by the
            // view model with a message; a disabled button would simply be skipped by the remote.
            enabled = !draft.saving,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Primary, contentColor = Ink),
            modifier = modifier.fillMaxWidth().padding(top = 18.dp).heightIn(min = 56.dp)
                .focusOutline(interaction, RoundedCornerShape(14.dp)).testTag("connection-submit"),
        ) {
            if (draft.saving) CircularProgressIndicator(color = Ink, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            Text(when {
                draft.saving && usesQuickConnect && draft.quickConnectCode != null -> stringResource(R.string.quick_waiting)
                draft.saving && usesQuickConnect -> stringResource(R.string.login_creating_code)
                draft.saving -> stringResource(R.string.login_connecting)
                usesQuickConnect && draft.quickConnectCode != null -> stringResource(R.string.login_new_code)
                usesQuickConnect -> stringResource(R.string.login_start_quick)
                usesAccount && draft.alsoConnect -> stringResource(R.string.login_both)
                usesAccount -> stringResource(R.string.login_sign_in)
                else -> stringResource(R.string.login_connect)
            }, modifier = Modifier.padding(start = if (draft.saving) 10.dp else 0.dp))
        }
}

@Composable
private fun ConnectedServiceSummary(kind: ServiceKind, expanded: Boolean, onToggle: () -> Unit) {
    val isAccount = kind == ServiceKind.JELLYFIN || kind == ServiceKind.EMBY || kind == ServiceKind.SEERR
    val stateText = stringResource(if (isAccount) R.string.account_signed_in else R.string.account_connected, kind.displayName)
    val actionText = stringResource(if (isAccount) {
        if (expanded) R.string.account_hide_login else R.string.account_show_login
    } else if (expanded) R.string.account_hide_connection else R.string.account_show_connection)
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val arrowRotation by animateFloatAsState(if (expanded) 180f else 0f, motionTween(SpoleMotion.ChangeMs), label = "connection-details-arrow")
    Surface(
        color = Success.copy(alpha = .09f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp)
            .testTag("connected-service-summary")
            .focusOutline(interaction, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = androidx.compose.foundation.LocalIndication.current,
                onClickLabel = actionText, onClick = onToggle)
            .semantics {
                role = Role.Button
                contentDescription = "$stateText. $actionText"
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Box(
                Modifier.size(38.dp).clip(CircleShape).background(Success.copy(alpha = .16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(app.reelstack.ui.components.SpoleIcons.DoneCircle, null, tint = Success, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(stateText, color = Success, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    actionText,
                    color = Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp),
                )
            }
            Icon(
                app.reelstack.ui.components.SpoleIcons.ChevronDown, null, tint = Muted,
                modifier = Modifier.size(22.dp).rotate(arrowRotation),
            )
        }
    }
}

@Composable
internal fun QuickConnectPanel(draft: ConnectionDraft) {
    val clipboard = androidx.compose.ui.platform.LocalClipboard.current
    val scope = rememberCoroutineScope()
    val television = (androidx.compose.ui.platform.LocalConfiguration.current.uiMode and
        android.content.res.Configuration.UI_MODE_TYPE_MASK) == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION
    var copied by remember(draft.quickConnectCode) { mutableStateOf(false) }
    if (television) {
        TvQuickConnectPanel(draft)
        return
    }
    AnimatedContent(
        targetState = draft.quickConnectCode,
        transitionSpec = { (fadeIn() togetherWith fadeOut()).using(SizeTransform(clip = false)) },
        label = "quick-connect-code",
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) { code ->
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SurfaceRaised,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (code == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 17.dp),
                ) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            app.reelstack.ui.components.SpoleIcons.Devices,
                            contentDescription = null,
                            tint = PrimarySoft,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(Modifier.padding(start = 14.dp)) {
                        Text(
                            stringResource(R.string.quick_login_without_password),
                            color = Color.White,
                            fontSize = 15.sp, lineHeight = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            stringResource(if (draft.kind == ServiceKind.SEERR) R.string.quick_seerr_intro else R.string.quick_jellyfin_intro),
                            color = Muted,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.onSurface, CircleShape))
                        Text(
                            stringResource(if (draft.quickConnectWaiting) R.string.quick_waiting else R.string.quick_finishing),
                            color = PrimarySoft,
                            fontSize = 12.sp, lineHeight = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 7.dp),
                        )
                    }
                    Text(
                        code.chunked(3).joinToString("  "),
                        color = Color.White,
                        fontSize = if (television) 44.sp else 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        modifier = Modifier.padding(top = 10.dp).testTag("setup-code"),
                    )
                    app.reelstack.ui.components.SpoleSecondaryButton(onClick = {
                        scope.launch { clipboard.setClipEntry(androidx.compose.ui.platform.ClipEntry(android.content.ClipData.newPlainText("Quick Connect", code))) }
                        copied = true
                    }) {
                        Text(stringResource(if (copied) R.string.quick_copied else R.string.quick_copy))
                    }
                    Text(
                        stringResource(if (television) R.string.quick_tv_instructions else R.string.quick_instructions),
                        color = Muted,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        }
    }
}

private fun Modifier.toggleableLogin(enabled: Boolean, checked: Boolean, onChange: (Boolean) -> Unit): Modifier =
    toggleable(value = checked, enabled = enabled, role = androidx.compose.ui.semantics.Role.Checkbox, onValueChange = onChange)

@Composable
private fun connectionChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.onSurface,
    selectedLabelColor = Ink,
    containerColor = SurfaceRaised,
    labelColor = app.reelstack.ui.theme.Text,
)

@Composable
private fun MessageCard(text: String, warning: Boolean) {
    val accent = if (warning) Caution else Warning
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.1f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth().padding(top = 11.dp),
    ) {
        Text(text, color = accent, fontSize = 12.sp, lineHeight = 16.sp, modifier = Modifier.padding(12.dp))
    }
}

@Composable
// A transparent border leaves the field at 1.24:1 against the page, which is not enough to
// identify it as a control. ControlOutline is 3.5:1 against Ink and satisfies WCAG 1.4.11.
private fun connectionFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Primary.copy(alpha = 0.72f),
    unfocusedBorderColor = app.reelstack.ui.theme.ControlOutline,
    disabledBorderColor = app.reelstack.ui.theme.ControlOutline.copy(alpha = 0.6f),
    focusedContainerColor = SurfaceRaised,
    unfocusedContainerColor = SurfaceRaised,
    disabledContainerColor = SurfaceRaised,
    cursorColor = Primary,
)
