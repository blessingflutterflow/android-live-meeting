package church.wdf.nosipho

import android.app.Application
import church.wdf.nosipho.data.AuthRepository
import church.wdf.nosipho.data.MeetingsRepository
import church.wdf.nosipho.data.RoomSessionHolder
import church.wdf.nosipho.data.TokenStore
import church.wdf.nosipho.data.network.NetworkModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual DI root — small app, no need for Hilt's ceremony. */
class WdfApplication : Application() {
    lateinit var tokenStore: TokenStore
        private set
    lateinit var authRepository: AuthRepository
        private set
    lateinit var meetingsRepository: MeetingsRepository
        private set
    lateinit var roomSessionHolder: RoomSessionHolder
        private set

    /**
     * Outlives any single screen — used for fire-and-forget calls that must
     * complete after their originating composable leaves (e.g. POST /leave when
     * the member exits the room; a composable-scoped call would be cancelled
     * mid-flight, leaving stale attendance the janitor can't clean up).
     */
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        tokenStore = TokenStore(this)
        val network = NetworkModule(tokenStore)
        authRepository = AuthRepository(tokenStore, network)
        meetingsRepository = MeetingsRepository(network)
        roomSessionHolder = RoomSessionHolder()
    }
}
