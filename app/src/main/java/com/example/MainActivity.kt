package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.data.MainTab
import com.example.ui.ArenaUiState
import com.example.ui.ArenaViewModel
import com.example.ui.components.ArenaToastOverlay
import com.example.ui.components.JoinMatchDialog
import com.example.ui.components.NotificationsDialog
import com.example.ui.components.QrPaymentDialog
import com.example.ui.components.RegisterDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.BorderStroke as ArenaBorderColor
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TournamentArenaTheme
import com.example.ui.theme.VioletLight
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
      navigationBarStyle = SystemBarStyle.dark(ObsidianBg.toArgb()),
    )
    setContent {
      TournamentArenaTheme {
        TournamentArenaApp()
      }
    }
  }
}

@Composable
fun TournamentArenaApp(vm: ArenaViewModel = viewModel()) {
  val state by vm.uiState.collectAsStateWithLifecycle()
  @Suppress("DEPRECATION")
  val clipboard = LocalClipboardManager.current

  LaunchedEffect(state.toast?.id) {
    if (state.toast != null) {
      delay(3500L)
      vm.dismissToast()
    }
  }

  Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
    if (!state.isAuthenticated) {
      AuthScreen(
        logoUrl = state.settings.logoUrl,
        busy = state.authBusy,
        onLogin = vm::login,
        onOpenRegister = vm::openRegisterDialog,
      )
    } else {
      if (state.selectedTab != MainTab.Wallet) {
        BackHandler { vm.selectTab(MainTab.Wallet) }
      }
      ArenaMainShell(
        state = state,
        onSelectTab = vm::selectTab,
        onOpenNotifications = vm::openNotifications,
        onRedeemCode = vm::redeemCode,
        onOpenQrModal = vm::openQrModal,
        onSubmitDeposit = vm::submitDeposit,
        onSubmitWithdraw = vm::submitWithdraw,
        onFilterChange = vm::setMatchFilter,
        onJoinClick = vm::openJoinModal,
        onCopyText = { text ->
          clipboard.setText(AnnotatedString(text))
          vm.showToast("Copied!")
        },
        onLogout = vm::logout,
        onShowError = { msg -> vm.showToast(msg, isError = true) },
      )
    }

    if (state.showRegisterDialog) {
      RegisterDialog(
        busy = state.authBusy,
        onDismiss = vm::closeRegisterDialog,
        onCreateAccount = vm::register,
      )
    }

    if (state.showNotificationsDialog) {
      NotificationsDialog(
        notifications = state.notifications,
        onDismiss = vm::closeNotifications,
      )
    }

    state.qrModalAmount?.let { amount ->
      QrPaymentDialog(
        amount = amount,
        qrCodeUrl = state.settings.qrCodeUrl,
        upiId = state.settings.upiId,
        onCopyUpi = { upi ->
          if (upi.isBlank() || upi == "Not Set") {
            vm.showToast("UPI not set", isError = true)
          } else {
            clipboard.setText(AnnotatedString(upi))
            vm.showToast("UPI Copied!")
          }
        },
        onDismiss = vm::closeQrModal,
      )
    }

    state.joinModalMatch?.let { match ->
      JoinMatchDialog(
        match = match,
        submitting = state.joinSubmitting,
        onDismiss = vm::closeJoinModal,
        onConfirm = vm::confirmJoinMatch,
      )
    }

    ArenaToastOverlay(
      toast = state.toast,
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(bottom = 96.dp),
    )
  }
}

@Composable
private fun ArenaMainShell(
  state: ArenaUiState,
  onSelectTab: (MainTab) -> Unit,
  onOpenNotifications: () -> Unit,
  onRedeemCode: (String, () -> Unit) -> Unit,
  onOpenQrModal: (String) -> Unit,
  onSubmitDeposit: (String, String, () -> Unit) -> Unit,
  onSubmitWithdraw: (String, String, () -> Unit) -> Unit,
  onFilterChange: (com.example.data.MatchFilter) -> Unit,
  onJoinClick: (com.example.data.ArenaMatch) -> Unit,
  onCopyText: (String) -> Unit,
  onLogout: () -> Unit,
  onShowError: (String) -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(ObsidianBg)
        .drawBehind {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(ElectricViolet.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(size.width * 0.2f, 0f),
                radius = size.width * 0.7f,
              )
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(CyanAccent.copy(alpha = 0.05f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height),
                radius = size.width * 0.6f,
              )
          )
        }
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      // Sticky Top Header
      Surface(
        color = CardSurface.copy(alpha = 0.92f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = DeepIndigo,
                border = BorderStroke(2.dp, ElectricViolet),
                modifier = Modifier.size(40.dp),
              ) {
                if (state.settings.logoUrl.isNotBlank()) {
                  AsyncImage(
                    model = state.settings.logoUrl,
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                } else {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.EmojiEvents,
                      contentDescription = stringResource(R.string.app_name),
                      tint = Color.White,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
              }
              Column {
                Text(
                  text = stringResource(R.string.app_name),
                  color = TextPrimary,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = (-0.3).sp,
                )
                Text(
                  text = stringResource(R.string.brand_tagline).uppercase(),
                  color = TextMuted,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Medium,
                  letterSpacing = 0.5.sp,
                )
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardSurfaceElevated)
                    .border(1.dp, ArenaBorderColor, RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenNotifications)
                    .testTag("notifications_button"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Filled.Notifications,
                  contentDescription = stringResource(R.string.notifications_title),
                  tint = TextPrimary,
                  modifier = Modifier.size(19.dp),
                )
                if (state.hasUnreadNotifications) {
                  Box(
                    modifier =
                      Modifier.align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 7.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(CrimsonDanger)
                  )
                }
              }

              Box(
                modifier =
                  Modifier.clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(ElectricViolet, VioletLight)))
                    .clickable { onSelectTab(MainTab.Wallet) }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
                    .testTag("header_wallet_pill"),
                contentAlignment = Alignment.Center,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp),
                  )
                  Text(
                    text = "₹${state.userProfile.balance}",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
          HorizontalDivider(color = ArenaBorderColor)
        }
      }

      // Main Tab Content
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        when (state.selectedTab) {
          MainTab.Wallet ->
            WalletScreen(
              balance = state.userProfile.balance,
              settings = state.settings,
              transactions = state.transactions,
              busy = state.walletBusy,
              onRedeemCode = onRedeemCode,
              onOpenQrModal = onOpenQrModal,
              onSubmitDeposit = onSubmitDeposit,
              onSubmitWithdraw = onSubmitWithdraw,
            )
          MainTab.Matches ->
            MatchesScreen(
              matches = state.matches,
              currentUid = state.currentUid,
              filter = state.matchFilter,
              onFilterChange = onFilterChange,
              onJoinClick = onJoinClick,
              onCopyText = onCopyText,
            )
          MainTab.Profile ->
            ProfileScreen(
              email = state.userProfile.email,
              balance = state.userProfile.balance,
              settings = state.settings,
              onLogout = onLogout,
              onShowError = onShowError,
            )
        }
      }
    }

    // Floating Bottom Navigation Pill
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = CardSurface.copy(alpha = 0.96f),
      border = BorderStroke(1.dp, ArenaBorderColor),
      shadowElevation = 18.dp,
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 14.dp)
          .widthIn(max = 400.dp)
          .fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        BottomNavPillItem(
          label = stringResource(R.string.nav_wallet),
          icon = Icons.Filled.AccountBalanceWallet,
          selected = state.selectedTab == MainTab.Wallet,
          onClick = { onSelectTab(MainTab.Wallet) },
          modifier = Modifier.weight(1f).testTag("nav_wallet"),
        )
        BottomNavPillItem(
          label = stringResource(R.string.nav_matches),
          icon = Icons.Filled.SportsEsports,
          selected = state.selectedTab == MainTab.Matches,
          onClick = { onSelectTab(MainTab.Matches) },
          modifier = Modifier.weight(1f).testTag("nav_matches"),
        )
        BottomNavPillItem(
          label = stringResource(R.string.nav_profile),
          icon = Icons.Filled.Person,
          selected = state.selectedTab == MainTab.Profile,
          onClick = { onSelectTab(MainTab.Profile) },
          modifier = Modifier.weight(1f).testTag("nav_profile"),
        )
      }
    }
  }
}

@Composable
private fun BottomNavPillItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bgModifier =
    if (selected) {
      Modifier.background(Brush.linearGradient(listOf(ElectricViolet, VioletLight)))
    } else {
      Modifier.background(Color.Transparent)
    }

  Column(
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .then(bgModifier)
        .clickable(onClick = onClick)
        .padding(vertical = 8.dp, horizontal = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = if (selected) Color.White else TextMuted,
      modifier = Modifier.size(19.dp),
    )
    Text(
      text = label,
      color = if (selected) Color.White else TextMuted,
      fontSize = 11.sp,
      fontWeight = FontWeight.SemiBold,
    )
  }
}
