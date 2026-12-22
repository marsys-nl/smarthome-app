package network.marsys.smarthome.shared.feature.initialization

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import network.marsys.smarthome.shared.domain.authentication.AuthenticateUseCase
import network.marsys.smarthome.shared.domain.authentication.InvalidateAuthenticationUseCase
import network.marsys.smarthome.shared.domain.connection.CheckSystemHealthUseCase
import network.marsys.smarthome.shared.domain.connection.ConnectionState
import network.marsys.smarthome.shared.domain.connection.DownloadConfigurationUseCase
import network.marsys.smarthome.shared.domain.connection.EstablishConnectionUseCase
import network.marsys.smarthome.shared.library.core.Result
import network.marsys.smarthome.shared.library.store.ApplicationConfigurationRepository
import network.marsys.smarthome.shared.library.store.model.ConnectionConfiguration

internal class InitializationFixture(
    private val scope: TestScope,
    configuration: ConnectionConfiguration = ConnectionConfiguration.Backend(
        uri = "https://example.com",
        apiKey = null,
    ),
    checkSystemHealth: CheckSystemHealthUseCase = {
        Result.succeed(with = Unit)
    },
    downloadConfiguration: DownloadConfigurationUseCase = {
        Result.succeed(
            with = DownloadConfigurationUseCase.Response(
                authUri = "https://auth.example.com",
            ),
        )
    },
    authenticate: AuthenticateUseCase = { _, _ ->
        Result.succeed(with = Unit)
    },
    establishConnection: EstablishConnectionUseCase = {
        Result.succeed(with = Unit)
    },
    invalidateAuthentication: InvalidateAuthenticationUseCase = {
        Result.succeed(with = Unit)
    },
) {
    val connection = MutableStateFlow<ConnectionState>(
        value = ConnectionState.Disconnected,
    )

    val effects: List<InitializationScreenEffect>
        field = mutableListOf<InitializationScreenEffect>()

    val steps = mutableListOf<InitializationScreenState.Step>()

    val authentication: List<Pair<String, String>>
        field = mutableListOf<Pair<String, String>>()

    var invalidations: Int = 0
        private set

    val repository = FakeApplicationConfigurationRepository(
        connection = MutableStateFlow(value = configuration),
    )

    val subject = InitializationViewModel(
        applicationConfigurationRepository = repository,
        checkSystemHealthUseCase = {
            steps += InitializationScreenState.CheckSystemHealth
            checkSystemHealth.invoke()
        },
        downloadConfigurationUseCase = {
            steps += InitializationScreenState.DownloadConfiguration
            downloadConfiguration.invoke()
        },
        authenticateUseCase = { issuer, clientIdentifier ->
            steps += InitializationScreenState.Authenticate
            authentication += issuer to clientIdentifier
            authenticate.invoke(issuer, clientIdentifier)
        },
        establishConnectionUseCase = {
            steps += InitializationScreenState.SynchronizeApplicationState
            establishConnection.invoke()
        },
        invalidateAuthenticationUseCase = {
            invalidations++
            invalidateAuthentication.invoke()
        },
        observeConnectionUseCase = {
            connection
        },
        coroutineScope = scope.backgroundScope,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    fun run(block: InitializationFixture.(InitializationViewModel) -> Unit) {
        scope.backgroundScope.launch {
            subject.collect()
        }

        scope.backgroundScope.launch {
            subject.effect.collect { effect ->
                effects += effect
            }
        }

        scope.runCurrent()

        block.invoke(this, subject)
    }
}

internal class FakeApplicationConfigurationRepository(
    override val connection: MutableStateFlow<ConnectionConfiguration> =
        MutableStateFlow(value = ConnectionConfiguration.Unconfigured),
) : ApplicationConfigurationRepository {
    override suspend fun setConnectionConfiguration(configuration: ConnectionConfiguration) =
        this.connection.update { configuration }
}
