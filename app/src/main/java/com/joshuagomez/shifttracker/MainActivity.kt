package com.joshuagomez.shifttracker

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.joshuagomez.shifttracker.data.model.ShiftSummaryRow
import com.joshuagomez.shifttracker.ui.screens.AguinaldoScreen
import com.joshuagomez.shifttracker.ui.screens.DashboardScreen
import com.joshuagomez.shifttracker.ui.screens.HistoryScreen
import com.joshuagomez.shifttracker.ui.screens.PayScreen
import com.joshuagomez.shifttracker.ui.screens.SettingsScreen
import com.joshuagomez.shifttracker.ui.theme.HtmlBlue
import com.joshuagomez.shifttracker.ui.theme.HtmlErr
import com.joshuagomez.shifttracker.ui.theme.HtmlMute
import com.joshuagomez.shifttracker.ui.theme.HtmlNavy
import com.joshuagomez.shifttracker.ui.theme.HtmlSoft
import com.joshuagomez.shifttracker.ui.theme.ShiftTrackerTheme
import com.joshuagomez.shifttracker.ui.viewmodel.ShiftUiState
import com.joshuagomez.shifttracker.ui.viewmodel.ShiftViewModel
import com.joshuagomez.shifttracker.ui.viewmodel.UiEvent

private enum class HtmlTab(val label: String, val icon: ImageVector) {
    HOME("Inicio", Icons.Default.Home),
    SHIFTS("Turnos", Icons.Default.FormatListBulleted),
    PAY("Pagos", Icons.Default.AccountBalanceWallet),
    SET("Ajustes", Icons.Default.Tune)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as ShiftTrackerApp
        val factory = ShiftViewModel.Factory(app.repository, app.excelExporter)

        setContent {
            val viewModel: ShiftViewModel = viewModel(factory = factory)
            val state by viewModel.uiState.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }
            val context = LocalContext.current

            LaunchedEffect(Unit) {
                viewModel.events.collect { event ->
                    when (event) {
                        is UiEvent.Message -> snackbarHostState.showSnackbar(event.text)
                        is UiEvent.Vibrate -> triggerHaptic(context)
                        is UiEvent.ShareFile -> {
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                event.file
                            )
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = event.mimeType
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            startActivity(Intent.createChooser(shareIntent, event.title))
                        }
                    }
                }
            }

            ShiftTrackerTheme(darkTheme = state.settings.darkThemeEnabled) {
                UnifiedAppShell(
                    viewModel = viewModel,
                    state = state,
                    snackbarHostState = snackbarHostState
                )
            }
        }
    }

    private fun triggerHaptic(context: Context) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                v.vibrate(VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
    }
}

@Composable
private fun UnifiedAppShell(
    viewModel: ShiftViewModel,
    state: ShiftUiState,
    snackbarHostState: SnackbarHostState
) {
    var currentTab by remember { mutableStateOf(HtmlTab.HOME) }
    var showAguinaldo by remember { mutableStateOf(false) }
    var openAddOnShifts by remember { mutableStateOf(false) }
    var externalDetailRow by remember { mutableStateOf<ShiftSummaryRow?>(null) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!showAguinaldo) {
                HtmlBottomNavigationBar(
                    currentTab = currentTab,
                    pendingCount = state.pendingShiftCount,
                    onSelectTab = { currentTab = it }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            if (showAguinaldo) {
                AguinaldoScreen(
                    state = state,
                    onBack = { showAguinaldo = false }
                )
            } else {
                when (currentTab) {
                    HtmlTab.HOME -> DashboardScreen(
                        state = state,
                        onSelectPeriodMode = viewModel::setHomePeriodMode,
                        onStepPeriod = viewModel::stepHomePeriod,
                        onSelectJob = viewModel::selectJob,
                        onClockIn = viewModel::clockIn,
                        onClockOut = viewModel::clockOut,
                        onOpenManualShift = {
                            openAddOnShifts = true
                            currentTab = HtmlTab.SHIFTS
                        },
                        onOpenShiftDetail = { row ->
                            externalDetailRow = row
                            currentTab = HtmlTab.SHIFTS
                        },
                        onOpenPendingShifts = {
                            viewModel.openPendingShiftsShortcut()
                            currentTab = HtmlTab.SHIFTS
                        },
                        onGoAllShifts = { currentTab = HtmlTab.SHIFTS },
                        onOpenAguinaldo = { showAguinaldo = true }
                    )

                    HtmlTab.SHIFTS -> HistoryScreen(
                        state = state,
                        externalDetailRow = externalDetailRow,
                        onConsumeExternalDetail = { externalDetailRow = null },
                        openAddInitially = openAddOnShifts,
                        onConsumeOpenAddInitially = { openAddOnShifts = false },
                        onSelectPeriodMode = viewModel::setHistoryPeriodMode,
                        onStepPeriod = viewModel::stepHistoryPeriod,
                        onSelectStatusFilter = viewModel::setHistoryStatusFilter,
                        onSelectTagFilter = viewModel::setHistoryTagFilter,
                        onSearchQueryChange = viewModel::setHistorySearchQuery,
                        onToggleGroupByTag = viewModel::toggleHistoryGroupByTag,
                        onToggleSelectionMode = viewModel::toggleHistorySelectionMode,
                        onToggleShiftSelection = viewModel::toggleShiftSelection,
                        onSelectAllVisible = viewModel::selectAllVisibleShifts,
                        onMarkShiftsPaid = viewModel::markShiftsAsPaid,
                        onDeleteShifts = viewModel::deleteShifts,
                        onAddShift = viewModel::addPreviousShift,
                        onUpdateShift = viewModel::updateShift,
                        onExportWeeklyXlsx = viewModel::exportWeeklyXlsx,
                        onExportMonthlyXlsx = viewModel::exportMonthlyXlsx
                    )

                    HtmlTab.PAY -> PayScreen(
                        state = state,
                        onRecordPayment = viewModel::recordFifoPayment,
                        onDeletePayment = viewModel::deletePayment,
                        onSaveDeduction = viewModel::saveDeduction,
                        onDeleteDeduction = viewModel::deleteDeduction
                    )

                    HtmlTab.SET -> SettingsScreen(
                        state = state,
                        onUpdateRate = viewModel::updateHourlyRate,
                        onUpdateCurrency = viewModel::updateCurrency,
                        onUpdateBakeryName = viewModel::updateBakeryName,
                        onUpdateEmployeeName = viewModel::updateEmployeeName,
                        onPickLogo = viewModel::setLogoFromUri,
                        onRemoveLogo = viewModel::removeLogo,
                        onToggleDarkTheme = viewModel::toggleDarkTheme,
                        onUpdateOvertime = viewModel::updateOvertime,
                        onSaveJob = viewModel::saveJob,
                        onDeleteJob = viewModel::deleteJob,
                        onExportCsv = viewModel::exportCsv,
                        onExportWeeklyXlsx = viewModel::exportWeeklyXlsx,
                        onExportMonthlyXlsx = viewModel::exportMonthlyXlsx,
                        onCreateBackup = viewModel::createBackup,
                        onRestoreBackupFile = viewModel::restoreBackupFile,
                        onRestoreBackupUri = viewModel::restoreBackupUri,
                        onClearAllData = viewModel::clearAllData,
                        onOpenAguinaldo = { showAguinaldo = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun HtmlBottomNavigationBar(
    currentTab: HtmlTab,
    pendingCount: Int,
    onSelectTab: (HtmlTab) -> Unit
) {
    Surface(
        color = Color.White,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            HtmlTab.entries.forEach { tab ->
                val selected = tab == currentTab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectTab(tab) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(58.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(if (selected) HtmlSoft else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (selected) HtmlBlue else HtmlMute,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) HtmlNavy else HtmlMute
                        )
                    }

                    if (tab == HtmlTab.SHIFTS && pendingCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(x = 18.dp, y = (-2).dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(HtmlErr)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (pendingCount > 99) "99+" else pendingCount.toString(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}
