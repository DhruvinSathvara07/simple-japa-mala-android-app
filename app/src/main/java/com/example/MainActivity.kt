package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.di.AppContainer
import com.example.ui.screens.ChantScreen
import com.example.ui.screens.MantrasScreen
import com.example.ui.screens.SadhanaScreen
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.IvoryCanvas
import com.example.ui.theme.JapmalaTheme
import com.example.ui.theme.TempleSaffron
import com.example.ui.theme.WarmApricot
import com.example.ui.theme.WarmUmber
import com.example.ui.viewmodel.JapmalaViewModelFactory
import com.example.ui.viewmodel.MalaViewModel
import com.example.ui.viewmodel.MantrasViewModel
import com.example.ui.viewmodel.SadhanaViewModel

enum class JapmalaTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    CHANT(
        labelRes = R.string.nav_chant,
        selectedIcon = Icons.Filled.SelfImprovement,
        unselectedIcon = Icons.Outlined.SelfImprovement,
        testTag = "nav_tab_chant",
    ),
    MANTRAS(
        labelRes = R.string.nav_mantras,
        selectedIcon = Icons.Filled.AutoStories,
        unselectedIcon = Icons.Outlined.AutoStories,
        testTag = "nav_tab_mantras",
    ),
    SADHANA(
        labelRes = R.string.nav_sadhana,
        selectedIcon = Icons.Filled.Insights,
        unselectedIcon = Icons.Outlined.Insights,
        testTag = "nav_tab_sadhana",
    ),
}

class MainActivity : ComponentActivity() {
    private val appContainer: AppContainer by lazy { AppContainer(applicationContext) }
    private var activeMalaViewModel: MalaViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        setContent {
            JapmalaTheme {
                JapmalaApp(
                    appContainer = appContainer,
                    onBindMalaViewModel = { activeMalaViewModel = it },
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        activeMalaViewModel?.flushPendingProgress()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            appContainer.release()
        }
    }
}

@Composable
fun JapmalaApp(
    appContainer: AppContainer,
    onBindMalaViewModel: (MalaViewModel) -> Unit,
) {
    val factory = remember(appContainer) { JapmalaViewModelFactory(appContainer) }
    val malaViewModel: MalaViewModel = viewModel(factory = factory)
    val mantrasViewModel: MantrasViewModel = viewModel(factory = factory)
    val sadhanaViewModel: SadhanaViewModel = viewModel(factory = factory)
    onBindMalaViewModel(malaViewModel)

    var currentTab by rememberSaveable { mutableStateOf(JapmalaTab.CHANT) }

    BackHandler(enabled = currentTab != JapmalaTab.CHANT) {
        currentTab = JapmalaTab.CHANT
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Scaffold(
                containerColor = IvoryCanvas,
                contentWindowInsets = WindowInsets.safeDrawing,
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = EspressoInk,
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        JapmalaTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TempleSaffron,
                                    selectedTextColor = TempleSaffron,
                                    indicatorColor = WarmApricot,
                                    unselectedIconColor = WarmUmber,
                                    unselectedTextColor = WarmUmber,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    ScopedTabContent(
                        currentTab = currentTab,
                        malaViewModel = malaViewModel,
                        mantrasViewModel = mantrasViewModel,
                        sadhanaViewModel = sadhanaViewModel,
                        onNavigateToTab = { currentTab = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = IvoryCanvas,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = EspressoInk,
                        tonalElevation = 2.dp,
                    ) {
                        JapmalaTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(tab.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = TempleSaffron,
                                    selectedTextColor = TempleSaffron,
                                    indicatorColor = WarmApricot,
                                    unselectedIconColor = WarmUmber,
                                    unselectedTextColor = WarmUmber,
                                    disabledIconColor = Color.Gray,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                },
            ) { innerPadding ->
                ScopedTabContent(
                    currentTab = currentTab,
                    malaViewModel = malaViewModel,
                    mantrasViewModel = mantrasViewModel,
                    sadhanaViewModel = sadhanaViewModel,
                    onNavigateToTab = { currentTab = it },
                    modifier = Modifier.padding(innerPadding),
                )
            }
        }
    }
}

/**
 * Collects StateFlow strictly inside each active tab branch so bead taps, search input,
 * or audio state changes NEVER recompose the Scaffold, NavigationBar, or inactive screens.
 */
@Composable
private fun ScopedTabContent(
    currentTab: JapmalaTab,
    malaViewModel: MalaViewModel,
    mantrasViewModel: MantrasViewModel,
    sadhanaViewModel: SadhanaViewModel,
    onNavigateToTab: (JapmalaTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (currentTab) {
        JapmalaTab.CHANT -> {
            val malaState by malaViewModel.uiState.collectAsStateWithLifecycle()
            val ambientAudioState by malaViewModel.ambientAudioState.collectAsStateWithLifecycle()
            val mantraVoiceState by malaViewModel.mantraVoiceState.collectAsStateWithLifecycle()
            ChantScreen(
                state = malaState,
                ambientAudioState = ambientAudioState,
                mantraVoiceState = mantraVoiceState,
                onAdvanceBead = malaViewModel::advanceBead,
                onStartNextRound = malaViewModel::startNextRound,
                onUndoBead = malaViewModel::undoBead,
                onResetRound = malaViewModel::resetRound,
                onDismissBanner = malaViewModel::dismissCompletionBanner,
                onOpenMantras = { onNavigateToTab(JapmalaTab.MANTRAS) },
                onToggleTapAnywhere = malaViewModel::setTapAnywhereEnabled,
                onToggleBell = malaViewModel::setBellSoundEnabled,
                onToggleHaptics = malaViewModel::setHapticsEnabled,
                onToggleWakeLock = malaViewModel::setKeepScreenAwake,
                onSelectMaterial = malaViewModel::setBeadMaterial,
                onSelectBeadsPerMala = malaViewModel::setBeadsPerMala,
                onChangeDailySankalpa = malaViewModel::setDailySankalpa,
                onToggleAmbientMusic = malaViewModel::toggleAmbientMusic,
                onSelectAmbientTrack = malaViewModel::selectAmbientTrack,
                onSetAmbientVolume = malaViewModel::setAmbientVolume,
                onToggleMantraVoice = malaViewModel::setMantraVoiceEnabled,
                onSelectVoiceMode = malaViewModel::setMantraVoiceMode,
                onPreviewVoice = malaViewModel::previewActiveMantraVoice,
                modifier = modifier,
            )
        }
        JapmalaTab.MANTRAS -> {
            val mantrasState by mantrasViewModel.uiState.collectAsStateWithLifecycle()
            MantrasScreen(
                state = mantrasState,
                onSearchQueryChange = mantrasViewModel::onSearchQueryChange,
                onCategorySelected = mantrasViewModel::onCategorySelected,
                onToggleFavorite = mantrasViewModel::toggleFavorite,
                onSelectForChanting = { id ->
                    mantrasViewModel.selectActiveMantra(id)
                    onNavigateToTab(JapmalaTab.CHANT)
                },
                onSaveCustomMantra = mantrasViewModel::saveCustomMantra,
                onDeleteCustomMantra = mantrasViewModel::deleteCustomMantra,
                modifier = modifier,
            )
        }
        JapmalaTab.SADHANA -> {
            val sadhanaState by sadhanaViewModel.uiState.collectAsStateWithLifecycle()
            SadhanaScreen(
                state = sadhanaState,
                onUpdateDailySankalpa = sadhanaViewModel::updateDailySankalpa,
                onDeleteSession = sadhanaViewModel::deleteSession,
                onBeginChanting = { onNavigateToTab(JapmalaTab.CHANT) },
                modifier = modifier,
            )
        }
    }
}
