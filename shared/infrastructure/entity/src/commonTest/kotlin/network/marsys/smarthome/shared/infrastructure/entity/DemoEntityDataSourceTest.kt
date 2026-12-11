package network.marsys.smarthome.shared.infrastructure.entity

import de.infix.testBalloon.framework.core.testSuite
import dev.nmarsman.expect.api.expectThat
import dev.nmarsman.expect.assertions.isA
import dev.nmarsman.expect.assertions.isEqualTo
import dev.nmarsman.expect.assertions.isFalse
import dev.nmarsman.expect.assertions.isTrue
import dev.nmarsman.expect.assertions.single
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import network.marsys.smarthome.domain.capability.Brightness
import network.marsys.smarthome.domain.capability.Capability
import network.marsys.smarthome.domain.capability.Capability.Companion.optional
import network.marsys.smarthome.domain.capability.Capability.Companion.required
import network.marsys.smarthome.domain.capability.MeasureTemperature
import network.marsys.smarthome.domain.capability.Movement
import network.marsys.smarthome.domain.capability.OnOff
import network.marsys.smarthome.domain.capability.Opened
import network.marsys.smarthome.domain.capability.Position
import network.marsys.smarthome.domain.capability.TargetTemperature
import network.marsys.smarthome.domain.capability.ThermostatMode
import network.marsys.smarthome.domain.capability.ThermostatStatus
import network.marsys.smarthome.domain.entity.Blind
import network.marsys.smarthome.domain.entity.Cover
import network.marsys.smarthome.domain.entity.EntityIdentifier
import network.marsys.smarthome.domain.entity.Light
import network.marsys.smarthome.domain.entity.Thermostat
import network.marsys.smarthome.domain.entity.naming
import network.marsys.smarthome.domain.unit.celsius
import network.marsys.smarthome.domain.unit.percent
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

val DemoEntityDataSourceTest by testSuite(
    name = "Demo entity data source tests",
) {
    testSuite(
        name = "Executing capability actions",
    ) {
        test(name = "Executing an action on a read-only capability should not update the entity") {
            runTest {
                val entity = light(
                    control = Capability.Control.ReadOnly,
                )

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                subject.execute(OnOff.Toggle.Off(entity = entity.identifier))

                expectThat(subject.entities.value)
                    .single()
                    .isEqualTo(entity)
            }
        }

        test(name = "Executing an action on an unsupported capability should not update the entity") {
            runTest {
                val entity = light()

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                subject.execute(
                    Brightness.SetBrightness(
                        entity = entity.identifier,
                        brightness = 50.percent,
                    ),
                )

                expectThat(subject.entities.value)
                    .single()
                    .isEqualTo(entity)
            }
        }

        test(name = "Executing an action on a computed controllable capability should update its value") {
            runTest {
                val entity = light(
                    origin = Capability.Origin.Computed,
                    control = Capability.Control.Controllable,
                )

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                subject.execute(
                    OnOff.Toggle.Off(entity = entity.identifier),
                )

                expectThat(subject.entities.value)
                    .single()
                    .isA<Light>()
                    .get(Light::state)
                    .isA<Light.State.Known>()
                    .get(Light.State.Known::onOff)
                    .isEqualTo(
                        required(
                            value = OnOff(
                                current = false,
                                control = Capability.Control.Controllable,
                            ),
                            origin = Capability.Origin.Computed,
                        ),
                    )
            }
        }

        test(name = "Executing a movement action on a read-only capability should not start a simulation") {
            runTest {
                val entity = blind(
                    position = 0,
                    movementControl = Capability.Control.ReadOnly,
                )

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                subject.execute(Movement.Move.Open(entity = entity.identifier))

                tick(500.milliseconds)

                expectThat(subject.entities.value)
                    .single()
                    .isEqualTo(entity)
            }
        }
    }

    testSuite(
        name = "Cover simulations",
    ) {
        test(name = "Opening a cover with position should increase its position and mark it as opened") {
            runTest {
                val entity = blind(position = 0)

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                subject.execute(
                    Movement.Move.Open(entity = entity.identifier),
                )

                tick()

                val control = subject.coverState().control

                expectThat(control.position)
                    .isEqualTo(
                        optional(Position(current = 1.percent)),
                    )

                expectThat(control.opened)
                    .isEqualTo(
                        required(
                            value = Opened(current = true),
                            origin = Capability.Origin.Computed,
                        ),
                    )

                expectThat(control.movement)
                    .isEqualTo(
                        optional(
                            Movement(current = Movement.Direction.Opening),
                        ),
                    )
            }
        }

        test(name = "Fully closing a cover with position should mark it as closed and stop movement") {
            runTest {
                val entity = blind(position = 1)

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                subject.execute(
                    Movement.Move.Close(entity = entity.identifier),
                )

                tick()

                val control = subject.coverState().control

                expectThat(control.position)
                    .isEqualTo(
                        optional(Position(current = 0.percent)),
                    )

                expectThat(control.opened)
                    .isEqualTo(
                        required(
                            value = Opened(current = false),
                            origin = Capability.Origin.Computed,
                        ),
                    )

                expectThat(control.movement)
                    .isEqualTo(
                        optional(
                            Movement(current = Movement.Direction.Idle),
                        ),
                    )

                val completed = subject.entities.value

                tick(500.milliseconds)

                expectThat(subject.entities.value)
                    .isEqualTo(completed)
            }
        }

        test(name = "Opening a cover without position should mark it as opened and stop movement") {
            runTest {
                val entity = blind(position = null)

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                subject.execute(
                    Movement.Move.Open(entity = entity.identifier),
                )

                tick(1_100.milliseconds)

                val control = subject.coverState().control

                expectThat(control.position)
                    .isEqualTo(Capability.Unsupported)

                expectThat(control.opened)
                    .isEqualTo(
                        required(
                            value = Opened(current = true),
                            origin = Capability.Origin.Reported,
                        ),
                    )

                expectThat(control.movement)
                    .isEqualTo(
                        optional(
                            Movement(current = Movement.Direction.Idle),
                        ),
                    )
            }
        }

        test(name = "Stopping a moving cover should stop its position from changing") {
            runTest {
                val entity = blind(position = 0)

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                subject.execute(
                    Movement.Move.Open(entity = entity.identifier),
                )

                tick()

                subject.execute(
                    Movement.Move.Stop(entity = entity.identifier),
                )

                tick(500.milliseconds)

                val control = subject.coverState().control

                expectThat(control.position)
                    .isEqualTo(
                        optional(Position(current = 1.percent)),
                    )

                expectThat(control.movement)
                    .isEqualTo(
                        optional(
                            Movement(current = Movement.Direction.Idle),
                        ),
                    )

                expectThat(control.opened.value.current)
                    .isTrue()
            }
        }
    }

    testSuite(name = "Thermostat simulations") {
        test(name = "A heating thermostat should increase the measured temperature") {
            runTest {
                val entity = thermostat(
                    mode = ThermostatMode.Mode.Heat,
                    measured = 18.0,
                    target = 22.0,
                )

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                tick()

                val state = subject.thermostatState()
                val measured = state.temperatures.current

                expectThat(measured.value.current > 18.celsius)
                    .isTrue()

                expectThat(measured.control)
                    .isEqualTo(Capability.Control.ReadOnly)

                expectThat(measured.origin)
                    .isEqualTo(Capability.Origin.Reported)

                expectThat(state.status)
                    .isEqualTo(
                        required(
                            value = ThermostatStatus(
                                current = ThermostatStatus.Status.Heating,
                            ),
                            origin = Capability.Origin.Computed,
                        ),
                    )
            }
        }

        test(name = "A cooling thermostat should decrease the measured temperature") {
            runTest {
                val entity = thermostat(
                    mode = ThermostatMode.Mode.Cool,
                    measured = 25.0,
                    target = 22.0,
                )

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                tick()

                val state = subject.thermostatState()

                expectThat(state.temperatures.current.value.current < 25.celsius)
                    .isTrue()

                expectThat(state.status.value.current)
                    .isEqualTo(ThermostatStatus.Status.Cooling)
            }
        }

        test(name = "A thermostat reaching its target temperature should become idle") {
            runTest {
                val entity = thermostat(
                    mode = ThermostatMode.Mode.Heat,
                    measured = 21.999,
                    target = 22.0,
                    status = ThermostatStatus.Status.Heating,
                )

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                tick()

                val state = subject.thermostatState()

                expectThat(state.temperatures.current.value.current)
                    .isEqualTo(22.celsius)

                expectThat(state.status.value.current)
                    .isEqualTo(ThermostatStatus.Status.Idle)
            }
        }

        test(name = "Turning off a thermostat should update its status without changing the measured temperature") {
            runTest {
                val entity = thermostat(
                    mode = ThermostatMode.Mode.Heat,
                    measured = 18.0,
                    target = 22.0,
                    status = ThermostatStatus.Status.Heating,
                )

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                subject.execute(
                    OnOff.Toggle.Off(entity = entity.identifier),
                )

                tick()

                val state = subject.thermostatState()

                expectThat(state.onOff.value.current)
                    .isFalse()

                expectThat(state.temperatures.current.value.current)
                    .isEqualTo(18.celsius)

                expectThat(state.status.value.current)
                    .isEqualTo(ThermostatStatus.Status.Off)
            }
        }

        test(name = "A thermostat in heat mode should not cool even if cooling is supported") {
            runTest {
                val entity = thermostat(
                    mode = ThermostatMode.Mode.Heat,
                    measured = 25.0,
                    target = 22.0,
                )

                val subject = DemoEntityDataSource(
                    seed = listOf(entity),
                    scope = backgroundScope,
                )

                tick(500.milliseconds)

                val state = subject.thermostatState()

                expectThat(state.temperatures.current.value.current)
                    .isEqualTo(25.celsius)

                expectThat(state.status.value.current)
                    .isEqualTo(ThermostatStatus.Status.Idle)
            }
        }
    }
}

private fun DemoEntityDataSource.coverState(): Cover.State.Known =
    entities.value.single().state as Cover.State.Known

private fun DemoEntityDataSource.thermostatState(): Thermostat.State.Known =
    entities.value.single().state as Thermostat.State.Known

@OptIn(ExperimentalCoroutinesApi::class)
private fun TestScope.tick(millis: Duration = 100.milliseconds) {
    advanceTimeBy(millis)
    runCurrent()
}

private fun light(
    origin: Capability.Origin = Capability.Origin.Reported,
    control: Capability.Control = Capability.Control.Controllable,
) = Light(
    identifier = EntityIdentifier("light.test"),
    naming = Light.naming(),
    state = Light.State.Known(
        onOff = required(
            value = OnOff(
                current = true,
                control = control,
            ),
            origin = origin,
        ),
        brightness = optional(null),
    ),
)

private fun blind(
    position: Int?,
    movementControl: Capability.Control = Capability.Control.Controllable,
) = Blind(
    identifier = EntityIdentifier("blind.test"),
    naming = Blind.naming(),
    state = Blind.State.Known(
        control = Cover.Control(
            opened = required(
                value = Opened(
                    current = position != null && position > 0,
                ),
                origin = when (position) {
                    null -> Capability.Origin.Reported
                    else -> Capability.Origin.Computed
                },
            ),
            position = optional(
                position?.let {
                    Position(current = it.percent)
                },
            ),
            movement = optional(
                Movement(
                    current = Movement.Direction.Idle,
                    control = movementControl,
                ),
            ),
        ),
    ),
)

private fun thermostat(
    mode: ThermostatMode.Mode,
    measured: Double,
    target: Double,
    status: ThermostatStatus.Status = ThermostatStatus.Status.Idle,
) = Thermostat(
    identifier = EntityIdentifier("thermostat.test"),
    naming = Thermostat.naming(),
    state = Thermostat.State.Known(
        onOff = required(OnOff(current = true)),
        mode = required(
            ThermostatMode(
                current = mode,
                configuration = ThermostatMode.Configuration(
                    supported = setOf(
                        ThermostatMode.Mode.Heat,
                        ThermostatMode.Mode.Cool,
                        ThermostatMode.Mode.Auto,
                    ),
                ),
            ),
        ),
        status = required(
            value = ThermostatStatus(current = status),
            origin = Capability.Origin.Computed,
        ),
        temperatures = Thermostat.Temperatures(
            current = required(
                MeasureTemperature(
                    current = measured.celsius,
                    context = Thermostat.TemperatureType.Current,
                ),
            ),
            target = required(TargetTemperature(current = target.celsius)),
        ),
    ),
)
