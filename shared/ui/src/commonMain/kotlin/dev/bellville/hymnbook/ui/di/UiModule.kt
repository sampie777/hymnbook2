package dev.bellville.hymnbook.ui.di

import dev.bellville.hymnbook.core.di.coreModule
import dev.bellville.hymnbook.core.di.platformModule
import dev.bellville.hymnbook.ui.AppViewModel
import dev.bellville.hymnbook.ui.PresentationViewModel
import dev.bellville.hymnbook.ui.SearchViewModel
import dev.bellville.hymnbook.ui.SongKey
import dev.bellville.hymnbook.ui.SongViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val uiModule = module {
    viewModelOf(::AppViewModel)
    viewModelOf(::SearchViewModel)
    viewModel { params ->
        val key: SongKey = params.get()
        SongViewModel(key, get(), get(), get(), get())
    }
    viewModel { params ->
        val key: SongKey = params.get()
        PresentationViewModel(key, get())
    }
}

/** Every shared module, in dependency order. The Android host starts Koin with these. */
val sharedModules = listOf(platformModule, coreModule, uiModule)
