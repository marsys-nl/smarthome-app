package network.marsys.smarthome.shared.application.hub.ports.outbound

import network.marsys.smarthome.domain.entity.Entity

fun interface EntityUpdater {
    suspend fun update(entity: Entity)
}
