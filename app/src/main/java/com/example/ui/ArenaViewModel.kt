package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.ArenaMatch
import com.example.data.ArenaNotification
import com.example.data.ArenaRepository
import com.example.data.ArenaTransaction
import com.example.data.MainTab
import com.example.data.MatchFilter
import com.example.data.MatchTimeUtils
import com.example.data.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class ToastMessage(
  val id: Long = System.currentTimeMillis(),
  val text: String,
  val isError: Boolean = false,
)

data class ArenaUiState(
  val isAuthenticated: Boolean = false,
  val currentUid: String? = null,
  val authBusy: Boolean = false,
  val showRegisterDialog: Boolean = false,
  val selectedTab: MainTab = MainTab.Wallet,
  val userProfile: UserProfile = UserProfile(),
  val settings: AppSettings = AppSettings(),
  val matches: List<ArenaMatch> = emptyList(),
  val matchFilter: MatchFilter = MatchFilter.Upcoming,
  val transactions: List<ArenaTransaction> = emptyList(),
  val notifications: List<ArenaNotification> = emptyList(),
  val hasUnreadNotifications: Boolean = false,
  val showNotificationsDialog: Boolean = false,
  val qrModalAmount: Long? = null,
  val joinModalMatch: ArenaMatch? = null,
  val joinSubmitting: Boolean = false,
  val walletBusy: Boolean = false,
  val isRefreshing: Boolean = false,
  val toast: ToastMessage? = null,
)

class ArenaViewModel(application: Application) : AndroidViewModel(application) {
  private val repo = ArenaRepository(application)

  private val _uiState = MutableStateFlow(ArenaUiState())
  val uiState: StateFlow<ArenaUiState> = _uiState.asStateFlow()

  private var pollingJob: Job? = null
  private var autoCancelJob: Job? = null

  init {
    val saved = repo.getSavedSession()
    if (saved != null) {
      _uiState.update {
        it.copy(
          isAuthenticated = true,
          currentUid = saved.uid,
          userProfile = it.userProfile.copy(email = saved.email),
        )
      }
      startRealtimeSync(saved.uid)
    }
  }

  fun selectTab(tab: MainTab) {
    _uiState.update { it.copy(selectedTab = tab) }
  }

  fun setMatchFilter(filter: MatchFilter) {
    _uiState.update { it.copy(matchFilter = filter) }
  }

  fun openRegisterDialog() {
    _uiState.update { it.copy(showRegisterDialog = true) }
  }

  fun closeRegisterDialog() {
    _uiState.update { it.copy(showRegisterDialog = false) }
  }

  fun dismissToast() {
    _uiState.update { it.copy(toast = null) }
  }

  fun showToast(message: String, isError: Boolean = false) {
    _uiState.update { it.copy(toast = ToastMessage(text = message, isError = isError)) }
  }

  fun login(email: String, password: String) {
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || password.isEmpty()) {
      showToast("Please enter email and password", isError = true)
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(authBusy = true) }
      runCatching { repo.signIn(cleanEmail, password) }
        .onSuccess { session ->
          _uiState.update {
            it.copy(
              authBusy = false,
              isAuthenticated = true,
              currentUid = session.uid,
              userProfile = UserProfile(email = session.email),
            )
          }
          showToast("Login Successful!")
          startRealtimeSync(session.uid)
        }
        .onFailure { err ->
          _uiState.update { it.copy(authBusy = false) }
          showToast(err.message ?: "Login failed", isError = true)
        }
    }
  }

  fun register(email: String, password: String) {
    val cleanEmail = email.trim()
    if (cleanEmail.isEmpty() || password.length < 6) {
      showToast("Enter a valid email and password (min 6 chars)", isError = true)
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(authBusy = true) }
      runCatching { repo.signUp(cleanEmail, password) }
        .onSuccess { session ->
          _uiState.update {
            it.copy(
              authBusy = false,
              showRegisterDialog = false,
              isAuthenticated = true,
              currentUid = session.uid,
              userProfile = UserProfile(email = session.email, balance = 0L),
            )
          }
          showToast("Account Created! Welcome to Tournament Arena.")
          startRealtimeSync(session.uid)
        }
        .onFailure { err ->
          _uiState.update { it.copy(authBusy = false) }
          showToast(err.message ?: "Registration failed", isError = true)
        }
    }
  }

  fun logout() {
    stopRealtimeSync()
    repo.clearSession()
    _uiState.value = ArenaUiState()
    showToast("Logged out")
  }

  fun refreshNow() {
    val uid = _uiState.value.currentUid ?: return
    viewModelScope.launch {
      _uiState.update { it.copy(isRefreshing = true) }
      syncAll(uid)
      _uiState.update { it.copy(isRefreshing = false) }
    }
  }

  fun redeemCode(code: String, onSuccessClear: () -> Unit) {
    val uid = _uiState.value.currentUid ?: return
    val clean = code.trim().uppercase()
    if (clean.isEmpty()) {
      showToast("Please enter a code!", isError = true)
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(walletBusy = true) }
      runCatching { repo.redeemCode(uid, clean) }
        .onSuccess { amt ->
          _uiState.update { it.copy(walletBusy = false) }
          onSuccessClear()
          showToast("Success! ₹$amt added to wallet.")
          syncAll(uid)
        }
        .onFailure { err ->
          _uiState.update { it.copy(walletBusy = false) }
          showToast(err.message ?: "Redeem failed", isError = true)
        }
    }
  }

  fun openQrModal(amountText: String) {
    val amt = amountText.trim().toLongOrNull()
    val settings = _uiState.value.settings
    if (amt == null || amt <= 0L) {
      showToast("Please enter amount first!", isError = true)
      return
    }
    if (amt < settings.minDeposit || amt > settings.maxDeposit) {
      showToast(
        "Amount must be between ₹${settings.minDeposit} and ₹${settings.maxDeposit}!",
        isError = true,
      )
      return
    }
    _uiState.update { it.copy(qrModalAmount = amt) }
  }

  fun closeQrModal() {
    _uiState.update { it.copy(qrModalAmount = null) }
  }

  fun submitDeposit(amountText: String, utr: String, onSuccessClear: () -> Unit) {
    val uid = _uiState.value.currentUid ?: return
    val amt = amountText.trim().toLongOrNull()
    val cleanUtr = utr.trim()
    val settings = _uiState.value.settings
    if (amt == null || cleanUtr.isEmpty()) {
      showToast("Enter Amount and UTR / Transaction ID", isError = true)
      return
    }
    if (amt < settings.minDeposit || amt > settings.maxDeposit) {
      showToast(
        "Amount must be between ₹${settings.minDeposit} and ₹${settings.maxDeposit}!",
        isError = true,
      )
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(walletBusy = true) }
      runCatching { repo.submitDeposit(uid, amt, cleanUtr) }
        .onSuccess {
          _uiState.update { it.copy(walletBusy = false, qrModalAmount = null) }
          onSuccessClear()
          showToast("Deposit Request Sent!")
          syncAll(uid)
        }
        .onFailure { err ->
          _uiState.update { it.copy(walletBusy = false) }
          showToast(err.message ?: "Deposit failed", isError = true)
        }
    }
  }

  fun submitWithdraw(amountText: String, upiId: String, onSuccessClear: () -> Unit) {
    val uid = _uiState.value.currentUid ?: return
    val amt = amountText.trim().toLongOrNull()
    val cleanUpi = upiId.trim()
    val settings = _uiState.value.settings
    if (amt == null || cleanUpi.isEmpty()) {
      showToast("Enter Amount and UPI ID", isError = true)
      return
    }
    if (amt < settings.minWithdraw || amt > settings.maxWithdraw) {
      showToast(
        "Withdraw amount must be between ₹${settings.minWithdraw} and ₹${settings.maxWithdraw}!",
        isError = true,
      )
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(walletBusy = true) }
      runCatching { repo.submitWithdraw(uid, amt, cleanUpi) }
        .onSuccess {
          _uiState.update { it.copy(walletBusy = false) }
          onSuccessClear()
          showToast("Withdraw Request Sent!")
          syncAll(uid)
        }
        .onFailure { err ->
          _uiState.update { it.copy(walletBusy = false) }
          showToast(err.message ?: "Withdrawal failed", isError = true)
        }
    }
  }

  fun openJoinModal(match: ArenaMatch) {
    val uid = _uiState.value.currentUid
    when {
      match.isFull -> showToast("Match FULL — no slots left", isError = true)
      match.status == "cancelled" -> showToast("Match cancelled", isError = true)
      match.status == "completed" -> showToast("Match completed", isError = true)
      match.isJoinedBy(uid) -> showToast("You have already joined this match", isError = true)
      else -> _uiState.update { it.copy(joinModalMatch = match, joinSubmitting = false) }
    }
  }

  fun closeJoinModal() {
    _uiState.update { it.copy(joinModalMatch = null, joinSubmitting = false) }
  }

  fun confirmJoinMatch(gameName: String, gameUid: String) {
    val uid = _uiState.value.currentUid ?: return
    val match = _uiState.value.joinModalMatch ?: return
    if (_uiState.value.joinSubmitting) return
    if (gameName.trim().isEmpty() || gameUid.trim().isEmpty()) {
      showToast("Enter Game Name & UID!", isError = true)
      return
    }

    viewModelScope.launch {
      _uiState.update { it.copy(joinSubmitting = true) }
      runCatching {
          repo.joinMatch(
            uid = uid,
            matchId = match.id,
            entryFee = match.entryFee,
            gameName = gameName,
            gameUid = gameUid,
          )
        }
        .onSuccess { paidFee ->
          _uiState.update { it.copy(joinSubmitting = false, joinModalMatch = null) }
          showToast("Joined successfully! ₹$paidFee deducted.")
          syncAll(uid)
        }
        .onFailure { err ->
          _uiState.update { it.copy(joinSubmitting = false) }
          showToast(err.message ?: "Join failed", isError = true)
          syncAll(uid)
        }
    }
  }

  fun openNotifications() {
    val currentIds = _uiState.value.notifications.map { it.id }.toSet()
    val merged = repo.getReadNotifIds() + currentIds
    repo.saveReadNotifIds(merged)
    _uiState.update { it.copy(showNotificationsDialog = true, hasUnreadNotifications = false) }
  }

  fun closeNotifications() {
    _uiState.update { it.copy(showNotificationsDialog = false) }
  }

  private fun startRealtimeSync(uid: String) {
    stopRealtimeSync()
    pollingJob =
      viewModelScope.launch {
        while (isActive) {
          syncAll(uid)
          delay(4_000L)
        }
      }
    autoCancelJob =
      viewModelScope.launch {
        delay(2_000L)
        while (isActive) {
          val currentMatches = _uiState.value.matches
          if (currentMatches.isNotEmpty()) {
            val msgs = runCatching { repo.autoCancelExpiredMatches(currentMatches) }.getOrNull()
            if (!msgs.isNullOrEmpty()) {
              showToast(msgs.first(), isError = true)
              syncAll(uid)
            }
          }
          delay(MatchTimeUtils.AUTO_CANCEL_INTERVAL_MS)
        }
      }
  }

  private fun stopRealtimeSync() {
    pollingJob?.cancel()
    pollingJob = null
    autoCancelJob?.cancel()
    autoCancelJob = null
  }

  private suspend fun syncAll(uid: String) {
    val profileRes = runCatching { repo.fetchUserProfile(uid) }
    val settingsRes = runCatching { repo.fetchSettings() }
    val matchesRes = runCatching { repo.fetchMatches() }
    val txnsRes = runCatching { repo.fetchUserTransactions(uid) }
    val notifsRes = runCatching { repo.fetchAndPruneNotifications() }

    val readIds = repo.getReadNotifIds()
    _uiState.update { prev ->
      val nextNotifs = notifsRes.getOrElse { prev.notifications }
      val unread = nextNotifs.any { it.id !in readIds }
      prev.copy(
        userProfile = profileRes.getOrElse { prev.userProfile },
        settings = settingsRes.getOrElse { prev.settings },
        matches = matchesRes.getOrElse { prev.matches },
        transactions = txnsRes.getOrElse { prev.transactions },
        notifications = nextNotifs,
        hasUnreadNotifications = if (prev.showNotificationsDialog) false else unread,
      )
    }
  }

  override fun onCleared() {
    super.onCleared()
    stopRealtimeSync()
  }
}
