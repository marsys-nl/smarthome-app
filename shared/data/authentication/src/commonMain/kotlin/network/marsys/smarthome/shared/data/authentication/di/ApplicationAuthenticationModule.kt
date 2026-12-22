package network.marsys.smarthome.shared.data.authentication.di

import network.marsys.smarthome.shared.data.authentication.AuthenticateUseCaseImpl
import network.marsys.smarthome.shared.data.authentication.InvalidateAuthenticationUseCaseImpl
import network.marsys.smarthome.shared.domain.authentication.AuthenticateUseCase
import network.marsys.smarthome.shared.domain.authentication.InvalidateAuthenticationUseCase
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val applicationAuthenticationModule = module {
    singleOf(::AuthenticateUseCaseImpl) bind AuthenticateUseCase::class
    singleOf(::InvalidateAuthenticationUseCaseImpl) bind InvalidateAuthenticationUseCase::class
}
