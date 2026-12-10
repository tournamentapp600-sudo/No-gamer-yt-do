package com.example.data

data class AuthSession(
  val uid: String,
  val email: String,
  val idToken: String,
  val refreshToken: String,
  val expiresAtMs: Long,
)

data class UserProfile(
  val email: String = "",
  val balance: Long = 0L,
  val createdAt: Long = 0L,
)

data class AppSettings(
  val logoUrl: String = "",
  val whatsapp: String = "",
  val email: String = "",
  val instagram: String = "",
  val youtube: String = "",
  val minDeposit: Long = 10L,
  val maxDeposit: Long = 50000L,
  val minWithdraw: Long = 100L,
  val maxWithdraw: Long = 10000L,
  val qrCodeUrl: String = "",
  val upiId: String = "",
  val description: String =
    "Welcome to Tournament Arena! Join daily tournaments, win exciting prizes, and withdraw your winnings directly to your UPI.",
)

data class JoinedPlayer(
  val uid: String = "",
  val gameName: String = "",
  val gameUid: String = "",
  val at: Long = 0L,
)

data class ArenaMatch(
  val id: String = "",
  val title: String = "Untitled Match",
  val imageUrl: String = "",
  val status: String = "upcoming",
  val matchDate: String = "",
  val matchTime: String = "",
  val totalSlots: Int = 100,
  val entryFee: Long = 0L,
  val prizePool: Long = 0L,
  val roomId: String = "",
  val roomPass: String = "",
  val createdAt: Long = 0L,
  val joined: Map<String, JoinedPlayer> = emptyMap(),
) {
  val joinedCount: Int
    get() = joined.size

  val slotsLeft: Int
    get() = (totalSlots - joinedCount).coerceAtLeast(0)

  val isFull: Boolean
    get() = joinedCount >= totalSlots

  fun isJoinedBy(uid: String?): Boolean {
    if (uid.isNullOrBlank()) return false
    return joined.values.any { it.uid == uid }
  }
}

data class ArenaTransaction(
  val id: String = "",
  val uid: String = "",
  val type: String = "",
  val amount: Long = 0L,
  val utr: String = "",
  val upiId: String = "",
  val status: String = "pending",
  val timestamp: Long = 0L,
)

data class ArenaNotification(
  val id: String = "",
  val title: String = "Notification",
  val message: String = "",
  val timestamp: Long = 0L,
)

enum class MainTab {
  Wallet,
  Matches,
  Profile,
}

enum class MatchFilter {
  Upcoming,
  MyMatches,
}
