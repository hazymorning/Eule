package io.github.hazymorning.zuhause.feature

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** A screen's state derived from [this], from its current value in the first composition. */
@Composable
public fun <S, T> StateFlow<S>.collectUiState(derive: (S) -> T): State<T> =
    remember(this) { map(derive).distinctUntilChanged() }
        .collectAsStateWithLifecycle(initialValue = remember(this) { derive(value) })
