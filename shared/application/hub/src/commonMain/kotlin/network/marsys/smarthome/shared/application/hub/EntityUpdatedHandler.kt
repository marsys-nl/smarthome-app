package network.marsys.smarthome.shared.application.hub

import network.marsys.smarthome.domain.platform.PlatformEvent
import network.marsys.smarthome.shared.application.hub.ports.outbound.EntityUpdater

internal class EntityUpdatedHandler(
    private val updater: EntityUpdater,
) : SmartHomeEventHandler.For<PlatformEvent.EntityUpdated>(
    select = platform<PlatformEvent.EntityUpdated>(),
) {
    override suspend fun on(event: PlatformEvent.EntityUpdated) {
        updater.update(entity = event.entity)
    }
}
