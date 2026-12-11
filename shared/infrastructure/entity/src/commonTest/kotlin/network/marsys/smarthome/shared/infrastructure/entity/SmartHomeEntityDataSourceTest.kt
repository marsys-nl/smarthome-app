package network.marsys.smarthome.shared.infrastructure.entity

import de.infix.testBalloon.framework.core.testSuite
import dev.nmarsman.expect.api.expectThat
import dev.nmarsman.expect.assertions.containsExactly
import dev.nmarsman.expect.assertions.isA
import dev.nmarsman.expect.assertions.isEmpty
import dev.nmarsman.expect.assertions.isEqualTo
import dev.nmarsman.expect.assertions.isFalse
import dev.nmarsman.expect.assertions.single
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import kotlinx.coroutines.flow.first
import network.marsys.smarthome.domain.capability.Brightness
import network.marsys.smarthome.domain.capability.Capability
import network.marsys.smarthome.domain.capability.Capability.Companion.optional
import network.marsys.smarthome.domain.capability.Capability.Companion.required
import network.marsys.smarthome.domain.capability.MeasureTemperature
import network.marsys.smarthome.domain.capability.OnOff
import network.marsys.smarthome.domain.entity.EntityIdentifier
import network.marsys.smarthome.domain.entity.Light
import network.marsys.smarthome.domain.entity.naming
import network.marsys.smarthome.domain.unit.celsius
import network.marsys.smarthome.domain.unit.percent
import network.marsys.smarthome.shared.application.hub.ports.outbound.EntityCapabilityUpdater
import network.marsys.smarthome.shared.library.core.Result

val SmartHomeEntityDataSourceTest by testSuite(
    name = "SmartHome entity data source tests",
) {
    val identifier = EntityIdentifier("light")

    val known = Light.State.Known(
        onOff = required(OnOff(current = true)),
        brightness = optional(Brightness(current = 50.percent)),
    )

    val entity = Light(
        identifier = identifier,
        naming = Light.naming(),
        state = known,
    )

    val unavailable = entity.copy(
        state = Light.State.Unknown,
    )

    testSuite(
        name = "Updating capabilities",
    ) {
        test(name = "Updating a capability of an unknown entity should fail") {
            withDataSource { subject ->
                val result = subject.update(
                    identifier = identifier,
                    capability = OnOff(current = false),
                )

                expectThat(result)
                    .isA<Result.Failure<EntityCapabilityUpdater.Reason>>()
                    .get(Result.Failure<EntityCapabilityUpdater.Reason>::value)
                    .isEqualTo(
                        expected = EntityCapabilityUpdater.Reason.EntityNotFound(
                            entity = identifier,
                        ),
                    )

                expectThat(subject.entities.value)
                    .isEmpty()
            }
        }

        test(name = "Updating a capability of an entity with unknown state should fail") {
            withDataSource { subject ->
                subject.update(entity = unavailable)

                val result = subject.update(
                    identifier = identifier,
                    capability = OnOff(current = false),
                )

                expectThat(result)
                    .isA<Result.Failure<EntityCapabilityUpdater.Reason>>()
                    .get(Result.Failure<EntityCapabilityUpdater.Reason>::value)
                    .isEqualTo(
                        expected = EntityCapabilityUpdater.Reason.EntityStateUnknown(
                            entity = identifier,
                        ),
                    )

                expectThat(subject.entities.value)
                    .single()
                    .isEqualTo(unavailable)
            }
        }

        test(name = "Updating an unsupported capability should fail") {
            withDataSource { subject ->
                subject.update(entity = entity)

                val capability = MeasureTemperature(
                    current = 20.celsius,
                )

                val result = subject.update(
                    identifier = identifier,
                    capability = capability,
                )

                expectThat(result)
                    .isA<Result.Failure<EntityCapabilityUpdater.Reason>>()
                    .get(Result.Failure<EntityCapabilityUpdater.Reason>::value)
                    .isEqualTo(
                        expected = EntityCapabilityUpdater.Reason.UnsupportedCapability(
                            entity = identifier,
                            capability = capability,
                        ),
                    )

                expectThat(subject.entities.value)
                    .single()
                    .isEqualTo(entity)
            }
        }

        test(name = "Updating a capability should preserve other entities") {
            withDataSource { subject ->
                val other = entity.copy(
                    identifier = EntityIdentifier("light.other"),
                )

                subject.update(entity = entity)
                subject.update(entity = other)

                val result = subject.update(
                    identifier = identifier,
                    capability = OnOff(current = false),
                )

                expectThat(result)
                    .isA<Result.Success<Unit>>()

                val expected = entity.copy(
                    state = known.copy(
                        onOff = required(OnOff(current = false)),
                    ),
                )

                expectThat(subject.entities.value.toList())
                    .isEqualTo(listOf(other, expected))
            }
        }
    }

    testSuite(
        name = "Updating entities",
    ) {
        test(name = "Updating a new entity should add it to the collection") {
            withDataSource { subject ->
                subject.update(entity = entity)

                expectThat(subject.entities.value)
                    .single()
                    .isEqualTo(entity)

                expectThat(subject.entity(identifier).first())
                    .isA<Light>()
                    .get(Light::state)
                    .isEqualTo(known)
            }
        }

        test(name = "Updating an existing entity should replace it and preserve the collection order") {
            withDataSource { subject ->
                val first = entity.copy(
                    identifier = EntityIdentifier("light.first"),
                )

                val last = entity.copy(
                    identifier = EntityIdentifier("light.last"),
                )

                subject.update(entity = first)
                subject.update(entity = entity)
                subject.update(entity = last)

                subject.update(entity = unavailable)

                expectThat(subject.entities.value.toList())
                    .containsExactly(unavailable, last, first)

                expectThat(subject.entity(identifier).first())
                    .isA<Light>()
                    .get(Light::state)
                    .isEqualTo(Light.State.Unknown)
            }
        }

        test(name = "Updating an unavailable entity should replace its known state") {
            withDataSource { subject ->
                subject.update(entity = entity)
                subject.update(entity = unavailable)

                expectThat(subject.entities.value)
                    .single()
                    .isA<Light>()
                    .get(Light::state)
                    .isEqualTo(Light.State.Unknown)
            }
        }

        test(name = "Updating a rediscovered entity should replace its unknown state") {
            withDataSource { subject ->
                subject.update(entity = unavailable)
                subject.update(entity = entity)

                expectThat(subject.entities.value)
                    .single()
                    .isA<Light>()
                    .get(Light::state)
                    .isEqualTo(known)
            }
        }

        test(name = "Updating an existing entity should replace its capability metadata and availability") {
            withDataSource { subject ->
                val updatedState = Light.State.Known(
                    onOff = required(
                        value = OnOff(
                            current = true,
                            control = Capability.Control.ReadOnly,
                        ),
                        origin = Capability.Origin.Computed,
                    ),
                    brightness = optional(null),
                )

                subject.update(entity = entity)
                subject.update(
                    entity = entity.copy(state = updatedState),
                )

                expectThat(subject.entities.value)
                    .single()
                    .isA<Light>()
                    .get(Light::state)
                    .isEqualTo(updatedState)
            }
        }
    }

    testSuite(name = "Updating capabilities") {
        test(name = "Updating a capability after an entity update should preserve its metadata") {
            withDataSource { subject ->
                val state = Light.State.Known(
                    onOff = Capability.Required(
                        value = OnOff(
                            current = true,
                            control = Capability.Control.ReadOnly,
                        ),
                        origin = Capability.Origin.Computed,
                    ),
                    brightness = optional(null),
                )

                subject.update(
                    entity = entity.copy(state = state),
                )

                val result = subject.update(
                    identifier = identifier,
                    capability = OnOff(
                        current = false,
                        control = Capability.Control.Controllable,
                    ),
                )

                expectThat(result is Result.Failure)
                    .isFalse()

                expectThat(subject.entities.value)
                    .single()
                    .isA<Light>()
                    .get(Light::state)
                    .isA<Light.State.Known>()
                    .get(Light.State.Known::onOff)
                    .isEqualTo(
                        Capability.Required(
                            value = OnOff(
                                current = false,
                                control = Capability.Control.ReadOnly,
                            ),
                            origin = Capability.Origin.Computed,
                        ),
                    )
            }
        }
    }
}

private suspend fun withDataSource(
    block: suspend (SmartHomeEntityDataSource) -> Unit,
) {
    val client = HttpClient(MockEngine) {
        engine {
            addHandler { request ->
                error("Unexpected HTTP request: ${request.url}")
            }
        }
    }

    try {
        block.invoke(SmartHomeEntityDataSource(client))
    } finally {
        client.close()
    }
}
