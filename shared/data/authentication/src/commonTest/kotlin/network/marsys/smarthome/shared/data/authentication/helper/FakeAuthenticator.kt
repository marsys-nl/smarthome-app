package network.marsys.smarthome.shared.data.authentication.helper

import network.marsys.smarthome.shared.data.authentication.ports.outbound.Authenticator
import network.marsys.smarthome.shared.library.core.Result

internal class FakeAuthenticator(
    private val onAuthenticate: suspend (String, String) -> Result<Unit, Authenticator.Reason> = { _, _ ->
        error("Unexpected authentication request")
    },
    private val onInvalidate: suspend () -> Unit = {
        error("Unexpected authentication invalidation")
    },
) : Authenticator {
    val requests: List<Pair<String, String>>
        field = mutableListOf<Pair<String, String>>()

    var invalidations: Int = 0
        private set

    override suspend fun authenticate(
        issuer: String,
        clientIdentifier: String,
    ): Result<Unit, Authenticator.Reason> {
        requests += issuer to clientIdentifier
        return onAuthenticate.invoke(issuer, clientIdentifier)
    }

    override suspend fun invalidate() {
        invalidations++
        onInvalidate.invoke()
    }
}
