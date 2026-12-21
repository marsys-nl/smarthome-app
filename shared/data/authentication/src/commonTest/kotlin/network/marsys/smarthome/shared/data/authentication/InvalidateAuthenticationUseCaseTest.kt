package network.marsys.smarthome.shared.data.authentication

import de.infix.testBalloon.framework.core.testSuite
import dev.nmarsman.expect.api.expectThat
import dev.nmarsman.expect.assertions.isA
import dev.nmarsman.expect.assertions.isEqualTo
import kotlinx.coroutines.test.runTest
import network.marsys.smarthome.shared.data.authentication.helper.FakeAuthenticator
import network.marsys.smarthome.shared.library.core.Result

val InvalidateAuthenticationUseCaseTest by testSuite(
    name = "Invalidate authentication use case tests",
) {
    test(name = "Should invalidate authentication and return success") {
        runTest {
            val authenticator = FakeAuthenticator(
                onInvalidate = {},
            )

            val useCase = InvalidateAuthenticationUseCaseImpl(
                authenticator = authenticator,
            )

            expectThat(useCase.invoke())
                .isA<Result.Success<Unit>>()

            expectThat(authenticator.invalidations)
                .isEqualTo(1)
        }
    }
}
