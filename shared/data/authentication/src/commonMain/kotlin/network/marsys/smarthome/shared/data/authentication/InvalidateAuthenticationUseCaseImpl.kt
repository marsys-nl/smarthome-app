package network.marsys.smarthome.shared.data.authentication

import network.marsys.smarthome.shared.data.authentication.ports.outbound.Authenticator
import network.marsys.smarthome.shared.domain.authentication.AuthenticateUseCase
import network.marsys.smarthome.shared.domain.authentication.InvalidateAuthenticationUseCase
import network.marsys.smarthome.shared.library.core.Result
import network.marsys.smarthome.shared.library.core.Result.Companion.succeed
import network.marsys.smarthome.shared.library.core.mapFailure

class InvalidateAuthenticationUseCaseImpl(
    private val authenticator: Authenticator,
) : InvalidateAuthenticationUseCase {
    override suspend fun invoke(): Result<Unit, Unit> =
        succeed(with = authenticator.invalidate())
}
