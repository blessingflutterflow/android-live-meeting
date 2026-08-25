package church.wdf.nosipho.data

import church.wdf.nosipho.data.network.dto.JoinResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Carries the [JoinResponse] from Meetings to Room across the nav boundary.
 *
 * Navigation-Compose routes are string args only, and the join payload
 * (LiveKit URL, token, canPublish, etc.) doesn't belong url-encoded into a
 * route — it's set here right before navigating, and read once RoomScreen
 * composes.
 */
class RoomSessionHolder {
    private val _active = MutableStateFlow<JoinResponse?>(null)
    val active: StateFlow<JoinResponse?> = _active.asStateFlow()

    fun set(join: JoinResponse) {
        _active.value = join
    }

    fun clear() {
        _active.value = null
    }
}
