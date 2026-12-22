package network.smarthome.shared.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import network.marsys.smarthome.shared.data.authentication.di.applicationAuthenticationModule
import network.marsys.smarthome.shared.data.connection.connectionDataModule
import network.marsys.smarthome.shared.feature.dashboard.DashboardViewModel
import network.marsys.smarthome.shared.feature.initialization.InitializationViewModel
import network.marsys.smarthome.shared.feature.onboarding.OnboardingViewModel
import network.marsys.smarthome.shared.feature.profile.ProfileViewModel
import network.marsys.smarthome.shared.feature.zone.ZoneViewModel
import network.marsys.smarthome.shared.feature.zones.ZonesViewModel
import network.marsys.smarthome.shared.infrastructure.authentication.di.infrastructureAuthenticationModule
import network.marsys.smarthome.shared.infrastructure.entity.di.infrastructureEntityModule
import network.marsys.smarthome.shared.infrastructure.hub.di.infrastructureHubModule
import network.marsys.smarthome.shared.library.core.coroutines.viewModelCoroutineScope
import network.marsys.smarthome.shared.library.design.SmartHomeTheme
import network.marsys.smarthome.shared.library.design.ThemeSelection
import network.marsys.smarthome.shared.library.i18n.TranslationProvider
import network.marsys.smarthome.shared.library.i18n.TranslationRepository
import network.marsys.smarthome.shared.library.i18n.memory.di.internationalizationModule
import network.marsys.smarthome.shared.library.network.networkModule
import network.marsys.smarthome.shared.library.store.AppearancePreferencesRepository
import network.marsys.smarthome.shared.modal.entity.EntityDetailModalViewModel
import network.smarthome.shared.library.di.smartHomeApplicationModule
import org.koin.compose.KoinApplication
import org.koin.compose.koinInject
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

private val viewModelModule = module {
    viewModel {
        DashboardViewModel(
            applicationConfigurationRepository = get(),
            entityRepository = get(),
            zoneRepository = get(),
            coroutineScope = viewModelCoroutineScope(),
        )
    }

    viewModel {
        InitializationViewModel(
            applicationConfigurationRepository = get(),
            authenticateUseCase = get(),
            checkSystemHealthUseCase = get(),
            downloadConfigurationUseCase = get(),
            establishConnectionUseCase = get(),
            observeConnectionUseCase = get(),
            invalidateAuthenticationUseCase = get(),
            coroutineScope = viewModelCoroutineScope(),
        )
    }

    viewModel {
        OnboardingViewModel(
            appearancePreferencesRepository = get(),
            applicationConfigurationRepository = get(),
            validateBackendUriUseCase = get(),
        )
    }

    viewModel {
        ProfileViewModel(
            applicationConfigurationRepository = get(),
            coroutineScope = viewModelCoroutineScope(),
        )
    }

    viewModel {
        EntityDetailModalViewModel(
            identifier = it.get(),
            entityRepository = get(),
            coroutineScope = viewModelCoroutineScope(),
        )
    }

    viewModel {
        ZonesViewModel(
            entityRepository = get(),
            zoneRepository = get(),
            coroutineScope = viewModelCoroutineScope(),
        )
    }

    viewModel {
        ZoneViewModel(
            identifier = it.get(),
            entityRepository = get(),
            zoneRepository = get(),
            coroutineScope = viewModelCoroutineScope(),
        )
    }
}

@Composable
fun SmartHomeApp(
    applicationModule: Module,
) {
    KoinApplication(
        configuration = koinConfiguration {
            modules(
                applicationModule,
                applicationAuthenticationModule,
                connectionDataModule,
                infrastructureAuthenticationModule,
                infrastructureEntityModule,
                infrastructureHubModule,
                internationalizationModule,
                networkModule,
                smartHomeApplicationModule,
                viewModelModule,
            )
        },
    ) {
        val appearancePreferencesRepository = koinInject<AppearancePreferencesRepository>()
        val translationRepository = koinInject<TranslationRepository>()

        val theme by appearancePreferencesRepository.theme
            .collectAsStateWithLifecycle(ThemeSelection.SystemDefault)

        TranslationProvider(
            repository = translationRepository,
        ) {
            SmartHomeTheme(
                theme = theme,
            ) {
                SmartHomeNavigation()
            }
        }
    }
}
