package app.atc.player

import android.app.Application
import android.content.ComponentName
import androidx.lifecycle.AndroidViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import app.atc.player.data.Airport
import app.atc.player.data.FeedRepository
import app.atc.player.data.Station
import app.atc.player.playback.PlaybackService
import com.google.common.util.concurrent.MoreExecutors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = FeedRepository(app)
    val airports: List<Airport> = repo.airports

    private var controller: MediaController? = null
    private var pending: Station? = null

    private val _current = MutableStateFlow<Station?>(null)
    val current: StateFlow<Station?> = _current.asStateFlow()
    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing.asStateFlow()
    private val _buffering = MutableStateFlow(false)
    val buffering: StateFlow<Boolean> = _buffering.asStateFlow()
    private val _error = MutableStateFlow(false)
    val error: StateFlow<Boolean> = _error.asStateFlow()

    private val _favorites = MutableStateFlow(repo.load(FeedRepository.FAVORITES))
    val favorites: StateFlow<List<Station>> = _favorites.asStateFlow()
    private val _recents = MutableStateFlow(repo.load(FeedRepository.RECENTS))
    val recents: StateFlow<List<Station>> = _recents.asStateFlow()
    private val _custom = MutableStateFlow(repo.load(FeedRepository.CUSTOM))
    val custom: StateFlow<List<Station>> = _custom.asStateFlow()
    private val _sleepEnd = MutableStateFlow(0L)
    val sleepEnd: StateFlow<Long> = _sleepEnd.asStateFlow()

    init {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            val c = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = c
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) { _playing.value = isPlaying }
                override fun onPlaybackStateChanged(state: Int) {
                    _buffering.value = state == Player.STATE_BUFFERING
                    if (state == Player.STATE_READY) _error.value = false
                }
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    _error.value = true
                }
            })
            // Re-attach to a session that outlived the activity.
            c.currentMediaItem?.let { mi ->
                _current.value = Station(
                    mi.mediaId, mi.mediaMetadata.title?.toString().orEmpty(),
                    mi.mediaMetadata.subtitle?.toString().orEmpty(),
                )
                _playing.value = c.isPlaying
            }
            pending?.let { play(it); pending = null }
        }, MoreExecutors.directExecutor())
    }

    fun play(s: Station) {
        val c = controller
        if (c == null) { pending = s; _current.value = s; return }
        _current.value = s
        _error.value = false
        c.setMediaItem(
            MediaItem.Builder().setMediaId(s.url).setUri(s.url)
                .setMediaMetadata(
                    MediaMetadata.Builder().setTitle(s.title).setSubtitle(s.subtitle)
                        .setArtist(s.subtitle).build(),
                ).build(),
        )
        c.prepare(); c.play()
        _recents.update { (listOf(s) + it.filter { r -> r.url != s.url }).take(12) }
        repo.save(FeedRepository.RECENTS, _recents.value)
    }

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            c.play()
        }
    }

    fun stop() { controller?.run { stop(); clearMediaItems() }; _current.value = null; setSleep(0) }

    fun isFavorite(s: Station) = _favorites.value.any { it.url == s.url }

    fun toggleFavorite(s: Station) {
        _favorites.update { if (it.any { f -> f.url == s.url }) it.filter { f -> f.url != s.url } else it + s }
        repo.save(FeedRepository.FAVORITES, _favorites.value)
    }

    fun addCustom(title: String, url: String) {
        val s = Station(url.trim(), title.trim().ifBlank { "Custom stream" }, "Custom stream")
        _custom.update { it.filter { c -> c.url != s.url } + s }
        repo.save(FeedRepository.CUSTOM, _custom.value)
    }

    /** One entry per line: a full URL, or a bare mount name like kjfk_twr. Optional "Name | value". */
    fun importCustom(text: String): Int {
        val added = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.mapNotNull { line ->
            val (name, value) = if ("|" in line) line.substringBefore("|").trim() to line.substringAfter("|").trim() else "" to line
            val url = when {
                value.startsWith("http://") || value.startsWith("https://") -> value
                Regex("[A-Za-z0-9_\\-]{3,40}").matches(value) -> app.atc.player.data.Catalog.DEFAULT_BASE + value.lowercase()
                else -> return@mapNotNull null
            }
            val title = name.ifBlank {
                if (value == url) url.substringAfterLast('/').substringBefore('?').uppercase().replace('_', ' ')
                else value.uppercase().replace('_', ' ')
            }
            Station(url, title.ifBlank { "Custom stream" }, "Custom stream")
        }
        if (added.isNotEmpty()) {
            _custom.update { old -> old.filter { o -> added.none { it.url == o.url } } + added }
            repo.save(FeedRepository.CUSTOM, _custom.value)
        }
        return added.size
    }

    fun removeCustom(s: Station) {
        _custom.update { it.filter { c -> c.url != s.url } }
        repo.save(FeedRepository.CUSTOM, _custom.value)
    }

    fun clearRecents() { _recents.value = emptyList(); repo.save(FeedRepository.RECENTS, emptyList()) }

    fun setSleep(minutes: Int) {
        PlaybackService.setSleepTimer(minutes)
        _sleepEnd.value = if (minutes > 0) System.currentTimeMillis() + minutes * 60_000L else 0L
    }

    override fun onCleared() { controller?.release(); super.onCleared() }
}
