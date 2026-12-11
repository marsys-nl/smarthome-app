package network.marsys.smarthome.shared.application.hub

import de.infix.testBalloon.framework.core.testSuite
import dev.nmarsman.expect.api.expectThat
import dev.nmarsman.expect.assertions.isEmpty
import dev.nmarsman.expect.assertions.isEqualTo
import dev.nmarsman.expect.assertions.single
import network.marsys.smarthome.domain.capability.Capability.Companion.optional
import network.marsys.smarthome.domain.capability.Capability.Companion.required
import network.marsys.smarthome.domain.capability.OnOff
import network.marsys.smarthome.domain.entity.Entity
import network.marsys.smarthome.domain.entity.EntityIdentifier
import network.marsys.smarthome.domain.entity.Light
import network.marsys.smarthome.domain.entity.naming
import network.marsys.smarthome.domain.platform.PlatformEvent
import kotlin.time.Instant

val EntityUpdatedHandlerTest by testSuite(
    name = "Entity updated handler tests",
) {
    val identifier = EntityIdentifier("light")

    val occurredAt = Instant.parse("2026-12-10T12:00:00Z")

    val entity = Light(
        identifier = identifier,
        naming = Light.naming(),
        state = Light.State.Known(
            onOff = required(OnOff(current = true)),
            brightness = optional(null),
        ),
    )

    test(name = "Handling an entity updated event should update the entity") {
        val updates = mutableListOf<Entity>()

        val subject = EntityUpdatedHandler(
            updater = { entity ->
                updates.add(entity)
            },
        )

        subject.handle(
            SmartHomeEvent.Platform(
                event = PlatformEvent.EntityUpdated(
                    entity = entity,
                    occurredAt = occurredAt,
                ),
            ),
        )

        expectThat(updates)
            .single()
            .isEqualTo(entity)
    }

    test(name = "Handling a capability updated event should not update the entity") {
        val updates = mutableListOf<Entity>()

        val subject = EntityUpdatedHandler(
            updater = { entity ->
                updates.add(entity)
            },
        )

        subject.handle(
            SmartHomeEvent.Platform(
                event = PlatformEvent.CapabilityUpdated(
                    identifier = identifier,
                    capability = OnOff(current = false),
                    occurredAt = occurredAt,
                ),
            ),
        )

        expectThat(updates)
            .isEmpty()
    }
}
