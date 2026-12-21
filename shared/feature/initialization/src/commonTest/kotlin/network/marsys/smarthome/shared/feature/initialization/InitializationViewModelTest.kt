package network.marsys.smarthome.shared.feature.initialization

import de.infix.testBalloon.framework.core.testSuite
import dev.nmarsman.expect.api.expectThat
import dev.nmarsman.expect.assertions.containsExactly
import dev.nmarsman.expect.assertions.isEmpty
import dev.nmarsman.expect.assertions.isEqualTo
import dev.nmarsman.expect.assertions.isTrue
import dev.nmarsman.expect.assertions.single
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import network.marsys.smarthome.shared.domain.authentication.AuthenticateUseCase
import network.marsys.smarthome.shared.domain.connection.CheckSystemHealthUseCase
import network.marsys.smarthome.shared.domain.connection.ConnectionState
import network.marsys.smarthome.shared.domain.connection.DownloadConfigurationUseCase
import network.marsys.smarthome.shared.domain.connection.EstablishConnectionUseCase
import network.marsys.smarthome.shared.library.core.Result.Companion.fail
import network.marsys.smarthome.shared.library.core.Result.Companion.succeed
import network.marsys.smarthome.shared.library.store.model.ConnectionConfiguration
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
val InitializationViewModelTest by testSuite(
    name = "Initialization view model tests",
) {
    testSuite(
        name = "Reset configuration",
    ) {
        test(name = "Requesting a reset should display a confirmation dialog without resetting the configuration yet") {
            runTest {
                val configuration = ConnectionConfiguration.Backend(
                    uri = "https://example.com",
                    apiKey = "api-key",
                )

                val fixture = InitializationFixture(
                    scope = this,
                    configuration = configuration,
                    checkSystemHealth = {
                        fail(with = CheckSystemHealthUseCase.Reason.Unreachable)
                    },
                )

                fixture.run { subject ->
                    subject.accept.invoke(InitializationScreenAction.ResetInitialization)

                    runCurrent()

                    expectThat(fixture.effects)
                        .single()
                        .isEqualTo(InitializationScreenEffect.DisplayConfirmResetInitializationDialog)

                    expectThat(fixture.repository.connection.value)
                        .isEqualTo(configuration)
                }
            }
        }

        test(name = "Confirming a reset should reset the connection configuration") {
            runTest {
                val fixture = InitializationFixture(
                    scope = this,
                    configuration = ConnectionConfiguration.Backend(
                        uri = "https://example.com",
                        apiKey = "api-key",
                    ),
                    checkSystemHealth = {
                        fail(with = CheckSystemHealthUseCase.Reason.Unreachable)
                    },
                )

                fixture.run { subject ->
                    subject.accept.invoke(InitializationScreenAction.ConfirmResetInitialization)

                    runCurrent()

                    expectThat(fixture.repository.connection.value)
                        .isEqualTo(ConnectionConfiguration.Unconfigured)
                }
            }
        }
    }

    testSuite(
        name = "Initialization",
    ) {
        test(name = "Initialization should not start until the state is collected") {
            runTest {
                val fixture = InitializationFixture(scope = this)

                runCurrent()

                expectThat(fixture.subject.state.current)
                    .isEqualTo(InitializationScreenState.Idle)

                expectThat(fixture.steps)
                    .isEmpty()

                fixture.run { subject ->
                    expectThat(subject.state.current)
                        .isEqualTo(InitializationScreenState.Complete)
                }
            }
        }

        test(name = "Initialization should be skipped when using demo mode") {
            runTest {
                val fixture = InitializationFixture(
                    scope = this,
                    configuration = ConnectionConfiguration.Demo,
                )

                fixture.run { subject ->
                    expectThat(subject.state.current)
                        .isEqualTo(InitializationScreenState.Done)

                    expectThat(fixture.steps)
                        .isEmpty()
                }
            }
        }

        test(name = "Successful initialization should execute all steps in order and transition to done") {
            runTest {
                val fixture = InitializationFixture(scope = this)

                fixture.run {
                    expectThat(fixture.subject.state.uri)
                        .isEqualTo("https://example.com")

                    expectThat(fixture.steps)
                        .containsExactly(
                            InitializationScreenState.CheckSystemHealth,
                            InitializationScreenState.DownloadConfiguration,
                            InitializationScreenState.Authenticate,
                            InitializationScreenState.SynchronizeApplicationState,
                        )

                    expectThat(fixture.authentication)
                        .single()
                        .isEqualTo(
                            "https://auth.example.com" to "smarthome-app",
                        )

                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.Complete)

                    advanceTimeBy(499.milliseconds)
                    runCurrent()

                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.Complete)

                    advanceTimeBy(1.milliseconds)
                    runCurrent()

                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.Done)

                    expectThat(fixture.invalidations)
                        .isEqualTo(0)
                }
            }
        }
    }

    testSuite(
        name = "Failure handling",
    ) {
        test(name = "Failing to check system health should abort initialization") {
            runTest {
                val fixture = InitializationFixture(
                    scope = this,
                    checkSystemHealth = {
                        fail(with = CheckSystemHealthUseCase.Reason.Unreachable)
                    },
                )

                fixture.run {
                    expectThat(fixture.subject.state.current)
                        .isEqualTo(
                            InitializationScreenState.Error(
                                step = InitializationScreenState.CheckSystemHealth,
                            ),
                        )

                    expectThat(fixture.steps)
                        .containsExactly(
                            InitializationScreenState.CheckSystemHealth,
                        )
                }
            }
        }

        test(name = "Failing to download configuration should abort initialization") {
            runTest {
                val fixture = InitializationFixture(
                    scope = this,
                    downloadConfiguration = {
                        fail(with = DownloadConfigurationUseCase.Reason.InvalidConfiguration)
                    },
                )

                fixture.run {
                    expectThat(fixture.subject.state.current)
                        .isEqualTo(
                            InitializationScreenState.Error(
                                step = InitializationScreenState.DownloadConfiguration,
                            ),
                        )

                    expectThat(fixture.steps)
                        .containsExactly(
                            InitializationScreenState.CheckSystemHealth,
                            InitializationScreenState.DownloadConfiguration,
                        )
                }
            }
        }

        test(name = "Failing to authenticate should abort initialization") {
            runTest {
                val fixture = InitializationFixture(
                    scope = this,
                    authenticate = { _, _ ->
                        fail(with = AuthenticateUseCase.Reason.Failed)
                    },
                )

                fixture.run {
                    expectThat(fixture.subject.state.current)
                        .isEqualTo(
                            InitializationScreenState.Error(
                                step = InitializationScreenState.Authenticate,
                            ),
                        )

                    expectThat(fixture.steps)
                        .containsExactly(
                            InitializationScreenState.CheckSystemHealth,
                            InitializationScreenState.DownloadConfiguration,
                            InitializationScreenState.Authenticate,
                        )

                    expectThat(fixture.invalidations)
                        .isEqualTo(0)
                }
            }
        }

        listOf(
            EstablishConnectionUseCase.Reason.Unreachable,
            EstablishConnectionUseCase.Reason.Timeout,
            EstablishConnectionUseCase.Reason.Unknown,
        ).forEach { reason ->
            test(
                name = "Failing to establish a connection ($reason) should abort " +
                    "initialization without invalidating authentication",
            ) {
                runTest {
                    val fixture = InitializationFixture(
                        scope = this,
                        establishConnection = {
                            fail(with = reason)
                        },
                    )

                    fixture.run {
                        expectThat(fixture.subject.state.current)
                            .isEqualTo(
                                InitializationScreenState.Error(
                                    step = InitializationScreenState.SynchronizeApplicationState,
                                ),
                            )

                        expectThat(fixture.steps)
                            .containsExactly(
                                InitializationScreenState.CheckSystemHealth,
                                InitializationScreenState.DownloadConfiguration,
                                InitializationScreenState.Authenticate,
                                InitializationScreenState.SynchronizeApplicationState,
                            )

                        expectThat(fixture.invalidations)
                            .isEqualTo(0)
                    }
                }
            }
        }

        test(
            name = "Failing to establish an unauthorized connection should " +
                "invalidate authentication and abort initialization",
        ) {
            runTest {
                val configuration = ConnectionConfiguration.Backend(
                    uri = "https://example.com",
                    apiKey = "api-key",
                )

                val fixture = InitializationFixture(
                    scope = this,
                    configuration = configuration,
                    establishConnection = {
                        fail(with = EstablishConnectionUseCase.Reason.Unauthorized)
                    },
                )

                fixture.run {
                    expectThat(fixture.subject.state.current)
                        .isEqualTo(
                            InitializationScreenState.Error(
                                step = InitializationScreenState.SynchronizeApplicationState,
                            ),
                        )

                    expectThat(fixture.steps)
                        .containsExactly(
                            InitializationScreenState.CheckSystemHealth,
                            InitializationScreenState.DownloadConfiguration,
                            InitializationScreenState.Authenticate,
                            InitializationScreenState.SynchronizeApplicationState,
                        )

                    expectThat(fixture.invalidations)
                        .isEqualTo(1)

                    expectThat(fixture.repository.connection.value)
                        .isEqualTo(configuration)
                }
            }
        }
    }

    testSuite(
        name = "Retry and connection monitoring",
    ) {
        test(name = "Retrying a failed initialization should restart initialization") {
            runTest {
                var fail = true
                val fixture = InitializationFixture(
                    scope = this,
                    checkSystemHealth = {
                        if (fail) {
                            fail(with = CheckSystemHealthUseCase.Reason.Unreachable)
                        } else {
                            succeed(with = Unit)
                        }
                    },
                )

                fixture.run {
                    expectThat(fixture.subject.state.current)
                        .isEqualTo(
                            InitializationScreenState.Error(
                                step = InitializationScreenState.CheckSystemHealth,
                            ),
                        )

                    fail = false

                    fixture.subject.accept(InitializationScreenAction.RetryInitialization)

                    runCurrent()

                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.Complete)

                    expectThat(fixture.steps)
                        .containsExactly(
                            InitializationScreenState.CheckSystemHealth,
                            InitializationScreenState.CheckSystemHealth,
                            InitializationScreenState.DownloadConfiguration,
                            InitializationScreenState.Authenticate,
                            InitializationScreenState.SynchronizeApplicationState,
                        )
                }
            }
        }

        test(name = "Retrying initialization should cancel an ongoing initialization") {
            runTest {
                var attempts = 0
                var cancelled = false

                val fixture = InitializationFixture(
                    scope = this,
                    checkSystemHealth = {
                        attempts++

                        if (attempts == 1) {
                            try {
                                awaitCancellation()
                            } finally {
                                cancelled = true
                            }
                        } else {
                            succeed(with = Unit)
                        }
                    },
                )

                fixture.run {
                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.CheckSystemHealth)

                    fixture.subject.accept(InitializationScreenAction.RetryInitialization)

                    runCurrent()

                    expectThat(cancelled)
                        .isTrue()

                    expectThat(attempts)
                        .isEqualTo(2)

                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.Complete)
                }
            }
        }

        test(name = "Losing the connection after initialization should restart initialization") {
            runTest {
                val fixture = InitializationFixture(scope = this)

                fixture.run {
                    advanceTimeBy(500.milliseconds)
                    runCurrent()

                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.Done)

                    fixture.connection.value = ConnectionState.Connected.Idle
                    runCurrent()

                    fixture.steps.clear()
                    fixture.connection.value = ConnectionState.Lost

                    runCurrent()

                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.Complete)

                    expectThat(fixture.steps)
                        .containsExactly(
                            InitializationScreenState.CheckSystemHealth,
                            InitializationScreenState.DownloadConfiguration,
                            InitializationScreenState.Authenticate,
                            InitializationScreenState.SynchronizeApplicationState,
                        )

                    advanceTimeBy(500.milliseconds)
                    runCurrent()

                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.Done)

                    expectThat(fixture.invalidations)
                        .isEqualTo(0)
                }
            }
        }

        test(name = "Losing the connection during initialization should not restart initialization") {
            runTest {
                val fixture = InitializationFixture(
                    scope = this,
                    checkSystemHealth = {
                        awaitCancellation()
                    },
                )

                fixture.run {
                    fixture.connection.value = ConnectionState.Lost
                    runCurrent()

                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.CheckSystemHealth)

                    expectThat(fixture.steps)
                        .containsExactly(
                            InitializationScreenState.CheckSystemHealth,
                        )
                }
            }
        }

        test(name = "Connection states other than lost should not restart initialization") {
            runTest {
                val fixture = InitializationFixture(scope = this)

                fixture.run {
                    advanceTimeBy(500.milliseconds)
                    runCurrent()

                    fixture.steps.clear()

                    val states = listOf(
                        ConnectionState.Connecting,
                        ConnectionState.Connected.Synchronizing,
                        ConnectionState.Connected.Idle,
                        ConnectionState.Disconnected,
                    )

                    states.forEach { state ->
                        fixture.connection.value = state
                        runCurrent()

                        expectThat(fixture.subject.state.current)
                            .isEqualTo(InitializationScreenState.Done)

                        expectThat(fixture.steps)
                            .isEmpty()
                    }
                }
            }
        }

        test(name = "Retrying initialization after an unauthorized connection should authenticate again") {
            runTest {
                var attempts = 0

                val fixture = InitializationFixture(
                    scope = this,
                    establishConnection = {
                        attempts++

                        if (attempts == 1) {
                            fail(with = EstablishConnectionUseCase.Reason.Unauthorized)
                        } else {
                            succeed(with = Unit)
                        }
                    },
                )

                fixture.run {
                    expectThat(fixture.subject.state.current)
                        .isEqualTo(
                            InitializationScreenState.Error(
                                step = InitializationScreenState.SynchronizeApplicationState,
                            ),
                        )

                    expectThat(fixture.invalidations)
                        .isEqualTo(1)

                    fixture.steps.clear()

                    fixture.subject.accept(
                        InitializationScreenAction.RetryInitialization,
                    )

                    runCurrent()

                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.Complete)

                    expectThat(fixture.steps)
                        .containsExactly(
                            InitializationScreenState.CheckSystemHealth,
                            InitializationScreenState.DownloadConfiguration,
                            InitializationScreenState.Authenticate,
                            InitializationScreenState.SynchronizeApplicationState,
                        )

                    expectThat(fixture.authentication.size)
                        .isEqualTo(2)

                    expectThat(fixture.invalidations)
                        .isEqualTo(1)

                    expectThat(attempts)
                        .isEqualTo(2)

                    advanceTimeBy(500.milliseconds)
                    runCurrent()

                    expectThat(fixture.subject.state.current)
                        .isEqualTo(InitializationScreenState.Done)
                }
            }
        }
    }
}
