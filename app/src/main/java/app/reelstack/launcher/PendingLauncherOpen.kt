package app.reelstack.launcher

import android.content.Intent
import app.reelstack.data.model.UserProfile
import app.reelstack.data.repository.ConnectionRepository
import app.reelstack.data.repository.SessionScope

/** A complete action owned by the session that received it, including while Compose starts. */
internal class PendingLauncherOpen private constructor(
    private val link: LauncherLink,
    private val owner: SessionScope,
    private val switchProfileId: String?,
) {
    private var consumed = false

    fun consume(repository: ConnectionRepository, selectProfile: (UserProfile) -> Unit,
        open: (LauncherLink, LauncherTarget.Open) -> Unit): LauncherTarget? {
        if (consumed) return null
        consumed = true
        if (!repository.isCurrent(owner)) return null
        var target = repository.resolve(link)
        if (target is LauncherTarget.SwitchToProfile) {
            // MainActivity is exported: a raw profile extra is never authority to switch accounts.
            if (switchProfileId != target.profile.id || owner.kidsMode) return null
            val profile = target.profile
            selectProfile(profile)
            if (repository.activeProfileId != profile.id) return null
            target = repository.resolve(link)
        }
        if (target is LauncherTarget.Open) open(link, target)
        return target
    }

    /** The sentence for what [consume] answered, when it did not open this link. */
    @androidx.annotation.StringRes
    fun messageFor(target: LauncherTarget?, repository: ConnectionRepository): Int? = target?.refusal(link, repository.isKidMode)

    companion object {
        fun from(intent: Intent, repository: ConnectionRepository): PendingLauncherOpen? {
            // NEW_TASK may resume a task whose original base intent was the short-lived
            // receiver. Android can then deliver that raw VIEW intent to MainActivity.
            // Resolve it with the same parser and account rules as the receiver, rather
            // than requiring the internal forwarding extras to have survived task reuse.
            if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
                val link = LauncherLinks.parse(intent.dataString) ?: return null
                val switchProfile = (repository.resolve(link) as? LauncherTarget.SwitchToProfile)?.profile?.id
                return PendingLauncherOpen(link, repository.captureSession(), switchProfile)
            }
            val kind = intent.getStringExtra("launcher_kind") ?: return null
            val user = intent.getStringExtra("launcher_user") ?: return null
            val action = intent.getStringExtra("launcher_action") ?: return null
            if (kind !in setOf("JELLYFIN", "EMBY") || action !in setOf("PLAY", "DETAILS", "LIBRARY", "PROFILE", "DISCOVER", "JULEKALENDER")) return null
            if (action == "PROFILE") {
                val link = LauncherLinks.parse("spole://profile?kind=${kind.lowercase(java.util.Locale.ROOT)}&user=$user") ?: return null
                if (link.userId != user) return null
                return PendingLauncherOpen(link, repository.captureSession(), intent.getStringExtra("launcher_switch_profile"))
            }
            if (action == "DISCOVER") {
                val id = intent.getStringExtra("launcher_discover") ?: return null
                val (type, tmdb) = LauncherLinks.discoverParts(id) ?: return null
                val link = LauncherLinks.parse("spole://discover?kind=${kind.lowercase(java.util.Locale.ROOT)}&user=$user" +
                    "&type=$type&tmdb=$tmdb") ?: return null
                // The parser checks type and tmdb; the round trip rejects anything it decoded or dropped.
                if (link.userId != user || link.discover != id) return null
                return PendingLauncherOpen(link, repository.captureSession(), intent.getStringExtra("launcher_switch_profile"))
            }
            if (action == "JULEKALENDER") {
                val series = intent.getStringExtra("launcher_series") ?: return null
                val season = intent.getIntExtra("launcher_season", 0)
                val link = LauncherLinks.parse("spole://julekalender?kind=${kind.lowercase(java.util.Locale.ROOT)}&user=$user" +
                    "&series=$series&season=$season") ?: return null
                if (link.userId != user || link.itemId != series || link.season != season) return null
                return PendingLauncherOpen(link, repository.captureSession(), intent.getStringExtra("launcher_switch_profile"))
            }
            val library = action == "LIBRARY"
            val id = intent.getStringExtra(if (library) "launcher_library" else "launcher_item") ?: return null
            // Reuse the external parser at this exported boundary, including its strict id checks.
            val host = if (library) "library" else "open"
            val parameter = if (library) "library" else "item"
            val fromStart = !library && action == "PLAY" && intent.getBooleanExtra("launcher_start", false)
            val actionQuery = if (library) "" else "&action=${action.lowercase(java.util.Locale.ROOT)}" + if (fromStart) "&start=0" else ""
            val link = LauncherLinks.parse("spole://$host?kind=${kind.lowercase(java.util.Locale.ROOT)}&user=$user&$parameter=$id$actionQuery")
                ?: return null
            // Compare the parsed values as well: query injection in an exported intent is invalid.
            if (link.userId != user || link.itemId != id || link.action.name != action) return null
            return PendingLauncherOpen(link, repository.captureSession(), intent.getStringExtra("launcher_switch_profile"))
        }
    }
}

internal fun ConnectionRepository.resolve(link: LauncherLink): LauncherTarget {
    val others = listProfiles().filterNot { it.isMain }
    return resolveLauncherTarget(link, list(""), activeProfileId, others, others.associate { it.id to list(it.id) })
}
