package network.marsys.smarthome.shared.domain.authentication

import network.marsys.smarthome.shared.library.core.Result

fun interface InvalidateAuthenticationUseCase {
    suspend operator fun invoke(): Result<Unit, Unit>
}
