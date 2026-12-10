package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.BuildConfig
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

class ArenaRepository(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val client =
    OkHttpClient.Builder()
      .connectTimeout(15, TimeUnit.SECONDS)
      .readTimeout(20, TimeUnit.SECONDS)
      .writeTimeout(20, TimeUnit.SECONDS)
      .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
  private val apiKey: String = BuildConfig.TOURNAMENT_FIREBASE_API_KEY
  private val dbBaseUrl: String = BuildConfig.TOURNAMENT_FIREBASE_DB_URL.trimEnd('/')

  fun getSavedSession(): AuthSession? {
    val uid = prefs.getString(KEY_UID, null) ?: return null
    val email = prefs.getString(KEY_EMAIL, "") ?: ""
    val idToken = prefs.getString(KEY_ID_TOKEN, null) ?: return null
    val refreshToken = prefs.getString(KEY_REFRESH_TOKEN, null) ?: return null
    val expiresAtMs = prefs.getLong(KEY_EXPIRES_AT, 0L)
    return AuthSession(uid, email, idToken, refreshToken, expiresAtMs)
  }

  private fun saveSession(session: AuthSession) {
    prefs.edit()
      .putString(KEY_UID, session.uid)
      .putString(KEY_EMAIL, session.email)
      .putString(KEY_ID_TOKEN, session.idToken)
      .putString(KEY_REFRESH_TOKEN, session.refreshToken)
      .putLong(KEY_EXPIRES_AT, session.expiresAtMs)
      .apply()
  }

  fun clearSession() {
    prefs.edit()
      .remove(KEY_UID)
      .remove(KEY_EMAIL)
      .remove(KEY_ID_TOKEN)
      .remove(KEY_REFRESH_TOKEN)
      .remove(KEY_EXPIRES_AT)
      .apply()
  }

  fun getReadNotifIds(): Set<String> {
    return prefs.getStringSet(KEY_READ_NOTIFS, emptySet())?.toSet() ?: emptySet()
  }

  fun saveReadNotifIds(ids: Set<String>) {
    prefs.edit().putStringSet(KEY_READ_NOTIFS, ids).apply()
  }

  suspend fun signIn(email: String, password: String): AuthSession =
    withContext(Dispatchers.IO) {
      val payload =
        JSONObject().apply {
          put("email", email)
          put("password", password)
          put("returnSecureToken", true)
        }
      val url =
        "https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=$apiKey"
      val respJson = postAuthJson(url, payload)
      val expiresSec = respJson.optString("expiresIn", "3600").toLongOrNull() ?: 3600L
      val session =
        AuthSession(
          uid = respJson.getString("localId"),
          email = respJson.optString("email", email),
          idToken = respJson.getString("idToken"),
          refreshToken = respJson.getString("refreshToken"),
          expiresAtMs = System.currentTimeMillis() + expiresSec * 1000L,
        )
      saveSession(session)
      session
    }

  suspend fun signUp(email: String, password: String): AuthSession =
    withContext(Dispatchers.IO) {
      val payload =
        JSONObject().apply {
          put("email", email)
          put("password", password)
          put("returnSecureToken", true)
        }
      val url = "https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$apiKey"
      val respJson = postAuthJson(url, payload)
      val expiresSec = respJson.optString("expiresIn", "3600").toLongOrNull() ?: 3600L
      val session =
        AuthSession(
          uid = respJson.getString("localId"),
          email = respJson.optString("email", email),
          idToken = respJson.getString("idToken"),
          refreshToken = respJson.getString("refreshToken"),
          expiresAtMs = System.currentTimeMillis() + expiresSec * 1000L,
        )
      saveSession(session)
      val userObj =
        JSONObject().apply {
          put("email", email)
          put("balance", 0L)
          put("createdAt", System.currentTimeMillis())
        }
      rtdbPut("users/${session.uid}", userObj.toString(), session.idToken)
      session
    }

  private suspend fun ensureValidSession(): AuthSession {
    val current =
      getSavedSession() ?: throw IllegalStateException("Session expired. Please sign in again.")
    if (System.currentTimeMillis() < current.expiresAtMs - 60_000L) {
      return current
    }
    return refreshSession(current)
  }

  private suspend fun refreshSession(session: AuthSession): AuthSession =
    withContext(Dispatchers.IO) {
      val payload =
        JSONObject().apply {
          put("grant_type", "refresh_token")
          put("refresh_token", session.refreshToken)
        }
      val url = "https://securetoken.googleapis.com/v1/token?key=$apiKey"
      val req =
        Request.Builder()
          .url(url)
          .post(payload.toString().toRequestBody(jsonMediaType))
          .build()
      client.newCall(req).execute().use { resp ->
        val bodyStr = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          if (resp.code == 400 || resp.code == 401) {
            clearSession()
          }
          throw IOException(parseFirebaseError(bodyStr, "Authentication refresh failed"))
        }
        val json = JSONObject(bodyStr)
        val expiresSec = json.optString("expires_in", "3600").toLongOrNull() ?: 3600L
        val updated =
          AuthSession(
            uid = json.optString("user_id", session.uid),
            email = session.email,
            idToken = json.getString("id_token"),
            refreshToken = json.optString("refresh_token", session.refreshToken),
            expiresAtMs = System.currentTimeMillis() + expiresSec * 1000L,
          )
        saveSession(updated)
        updated
      }
    }

  suspend fun fetchUserProfile(uid: String): UserProfile =
    withContext(Dispatchers.IO) {
      val raw = rtdbGet("users/$uid")
      if (raw.isBlank() || raw == "null") return@withContext UserProfile()
      val obj = JSONObject(raw)
      UserProfile(
        email = obj.optString("email", ""),
        balance = optLongSafe(obj, "balance", 0L),
        createdAt = optLongSafe(obj, "createdAt", 0L),
      )
    }

  suspend fun fetchSettings(): AppSettings =
    withContext(Dispatchers.IO) {
      val raw = rtdbGet("settings")
      if (raw.isBlank() || raw == "null") return@withContext AppSettings()
      val obj = JSONObject(raw)
      val desc =
        obj.optString("description", "").ifBlank { obj.optString("appDescription", "") }
      AppSettings(
        logoUrl = obj.optString("logoUrl", ""),
        whatsapp = obj.optString("whatsapp", ""),
        email = obj.optString("email", ""),
        instagram = obj.optString("instagram", ""),
        youtube = obj.optString("youtube", ""),
        minDeposit = optLongSafe(obj, "minDeposit", 10L),
        maxDeposit = optLongSafe(obj, "maxDeposit", 50000L),
        minWithdraw = optLongSafe(obj, "minWithdraw", 100L),
        maxWithdraw = optLongSafe(obj, "maxWithdraw", 10000L),
        qrCodeUrl = obj.optString("qrCodeUrl", ""),
        upiId = obj.optString("upiId", ""),
        description = desc.ifBlank { AppSettings().description },
      )
    }

  suspend fun fetchMatches(): List<ArenaMatch> =
    withContext(Dispatchers.IO) {
      val raw = rtdbGet("matches")
      if (raw.isBlank() || raw == "null") return@withContext emptyList()
      val root = JSONObject(raw)
      val list = mutableListOf<ArenaMatch>()
      val keys = root.keys()
      while (keys.hasNext()) {
        val id = keys.next()
        val obj = root.optJSONObject(id) ?: continue
        list.add(parseMatch(id, obj))
      }
      list
    }

  suspend fun fetchUserTransactions(uid: String): List<ArenaTransaction> =
    withContext(Dispatchers.IO) {
      val raw = rtdbGet("transactions")
      if (raw.isBlank() || raw == "null") return@withContext emptyList()
      val root = JSONObject(raw)
      val list = mutableListOf<ArenaTransaction>()
      val keys = root.keys()
      while (keys.hasNext()) {
        val id = keys.next()
        val obj = root.optJSONObject(id) ?: continue
        if (obj.optString("uid", "") != uid) continue
        list.add(
          ArenaTransaction(
            id = id,
            uid = uid,
            type = obj.optString("type", ""),
            amount = optLongSafe(obj, "amount", 0L),
            utr = obj.optString("utr", ""),
            upiId = obj.optString("upiId", ""),
            status = obj.optString("status", "pending"),
            timestamp = optLongSafe(obj, "timestamp", 0L),
          )
        )
      }
      list.sortedByDescending { it.timestamp }
    }

  suspend fun fetchAndPruneNotifications(): List<ArenaNotification> =
    withContext(Dispatchers.IO) {
      val raw = rtdbGet("notifications")
      if (raw.isBlank() || raw == "null") return@withContext emptyList()
      val root = JSONObject(raw)
      val cutoff = System.currentTimeMillis() - MatchTimeUtils.NOTIF_TTL_MS
      val valid = mutableListOf<ArenaNotification>()
      val expiredKeys = mutableListOf<String>()
      val keys = root.keys()
      while (keys.hasNext()) {
        val id = keys.next()
        val obj = root.optJSONObject(id)
        val ts = if (obj != null) optLongSafe(obj, "timestamp", 0L) else 0L
        if (obj == null || ts <= 0L || ts < cutoff) {
          expiredKeys.add(id)
        } else {
          valid.add(
            ArenaNotification(
              id = id,
              title = obj.optString("title", "Notification"),
              message = obj.optString("message", ""),
              timestamp = ts,
            )
          )
        }
      }
      expiredKeys.forEach { key -> runCatching { rtdbDelete("notifications/$key") } }
      if (expiredKeys.isNotEmpty()) {
        val currentRead = getReadNotifIds()
        val prunedRead = currentRead.filterNot { it in expiredKeys }.toSet()
        if (prunedRead.size != currentRead.size) {
          saveReadNotifIds(prunedRead)
        }
      }
      valid.sortedByDescending { it.timestamp }
    }

  suspend fun redeemCode(uid: String, rawCode: String): Long =
    withContext(Dispatchers.IO) {
      val code = rawCode.trim().uppercase()
      require(code.isNotEmpty()) { "Please enter a redeem code." }
      val codeRaw = rtdbGet("redeemCodes/$code")
      if (codeRaw.isBlank() || codeRaw == "null") {
        throw IllegalArgumentException("Invalid Code!")
      }
      val codeObj = JSONObject(codeRaw)
      if (codeObj.optString("status", "") == "used") {
        throw IllegalStateException("This code has already been used!")
      }
      val amt = optLongSafe(codeObj, "amount", 0L)
      if (amt <= 0L) throw IllegalStateException("Invalid code amount.")

      val balCommitted =
        runNumericTransaction("users/$uid/balance") { currentBal -> (currentBal ?: 0L) + amt }
      if (!balCommitted) throw IOException("Failed to credit wallet balance.")

      val patchCode =
        JSONObject().apply {
          put("status", "used")
          put("usedBy", uid)
          put("usedAt", System.currentTimeMillis())
        }
      rtdbPatch("redeemCodes/$code", patchCode.toString())

      logTransaction(
        uid = uid,
        type = "redeem",
        amount = amt,
        utr = "Code: $code",
        status = "approved",
      )
      amt
    }

  suspend fun submitDeposit(uid: String, amount: Long, utr: String) =
    withContext(Dispatchers.IO) {
      val txn =
        JSONObject().apply {
          put("uid", uid)
          put("type", "deposit")
          put("amount", amount)
          put("utr", utr.trim())
          put("status", "pending")
          put("timestamp", System.currentTimeMillis())
        }
      rtdbPost("transactions", txn.toString())
    }

  suspend fun submitWithdraw(uid: String, amount: Long, upiId: String) =
    withContext(Dispatchers.IO) {
      var insufficient = false
      val committed =
        runNumericTransaction("users/$uid/balance") { currentBal ->
          val bal = currentBal ?: 0L
          if (bal < amount) {
            insufficient = true
            null
          } else {
            bal - amount
          }
        }
      if (insufficient) throw IllegalStateException("Insufficient Balance!")
      if (!committed) throw IOException("Withdrawal failed. Please try again.")

      val txn =
        JSONObject().apply {
          put("uid", uid)
          put("type", "withdraw")
          put("amount", amount)
          put("upiId", upiId.trim())
          put("status", "pending")
          put("timestamp", System.currentTimeMillis())
        }
      rtdbPost("transactions", txn.toString())
    }

  suspend fun joinMatch(
    uid: String,
    matchId: String,
    entryFee: Long,
    gameName: String,
    gameUid: String,
  ): Long =
    withContext(Dispatchers.IO) {
      val cleanName = gameName.trim()
      val cleanUid = gameUid.trim()
      require(cleanName.isNotEmpty() && cleanUid.isNotEmpty()) {
        "Please enter Game Name and Game UID!"
      }

      val matchRaw = rtdbGet("matches/$matchId")
      if (matchRaw.isBlank() || matchRaw == "null") {
        throw IllegalStateException("Match not found!")
      }
      val matchObj = JSONObject(matchRaw)
      val preCheckMatch = parseMatch(matchId, matchObj)
      if (preCheckMatch.status == "cancelled") throw IllegalStateException("Match cancelled")
      if (preCheckMatch.status == "completed") throw IllegalStateException("Match completed")
      if (preCheckMatch.isFull) throw IllegalStateException("Match FULL — no slots left")
      if (preCheckMatch.isJoinedBy(uid)) {
        throw IllegalStateException("Already joined this match")
      }

      val actualFee = preCheckMatch.entryFee.takeIf { it >= 0L } ?: entryFee
      var balanceDeducted = false
      var joinSucceeded = false

      try {
        if (actualFee > 0L) {
          var insufficient = false
          val balCommitted =
            runNumericTransaction("users/$uid/balance") { currentBal ->
              val bal = currentBal ?: 0L
              if (bal < actualFee) {
                insufficient = true
                null
              } else {
                bal - actualFee
              }
            }
          if (insufficient) throw IllegalStateException("Insufficient Balance!")
          if (!balCommitted) throw IOException("Balance deduction failed")
          balanceDeducted = true
        }

        val joinKey = "j_${System.currentTimeMillis()}_${uid.take(6)}"
        var abortReason = "Match FULL or closed"
        val matchCommitted =
          runJsonTransaction("matches/$matchId") { current ->
            if (current == null) {
              abortReason = "Match not found!"
              return@runJsonTransaction null
            }
            val status = current.optString("status", "upcoming")
            if (status == "cancelled" || status == "completed") {
              abortReason = "Match $status"
              return@runJsonTransaction null
            }
            val totalSlots = optIntSafe(current, "totalSlots", 100)
            val joinedObj = current.optJSONObject("joined") ?: JSONObject()
            if (joinedObj.length() >= totalSlots) {
              abortReason = "Match FULL — no slots left"
              return@runJsonTransaction null
            }
            val keys = joinedObj.keys()
            while (keys.hasNext()) {
              val k = keys.next()
              val entry = joinedObj.optJSONObject(k)
              if (entry != null && entry.optString("uid", "") == uid) {
                abortReason = "Already joined this match"
                return@runJsonTransaction null
              }
            }
            val playerJson =
              JSONObject().apply {
                put("uid", uid)
                put("gameName", cleanName)
                put("gameUid", cleanUid)
                put("at", System.currentTimeMillis())
              }
            joinedObj.put(joinKey, playerJson)
            current.put("joined", joinedObj)
            current
          }

        if (!matchCommitted) {
          throw IllegalStateException(abortReason)
        }
        joinSucceeded = true

        runCatching {
          logTransaction(
            uid = uid,
            type = "match_join",
            amount = actualFee,
            utr = "Match: $matchId",
            status = "approved",
          )
        }
        actualFee
      } catch (err: Exception) {
        if (balanceDeducted && !joinSucceeded && actualFee > 0L) {
          val refunded =
            runCatching {
                runNumericTransaction("users/$uid/balance") { bal -> (bal ?: 0L) + actualFee }
              }
              .getOrDefault(false)
          if (refunded) {
            throw IllegalStateException("${err.message ?: "Join failed"} — ₹$actualFee refunded")
          } else {
            throw IllegalStateException("Join failed AND refund failed. Contact support!")
          }
        }
        throw err
      }
    }

  suspend fun autoCancelExpiredMatches(matches: List<ArenaMatch>): List<String> =
    withContext(Dispatchers.IO) {
      val now = System.currentTimeMillis()
      val messages = mutableListOf<String>()
      for (match in matches) {
        if (match.status != "upcoming") continue
        val startTs = MatchTimeUtils.getMatchStartTimestamp(match) ?: continue
        if (now < startTs + MatchTimeUtils.GRACE_PERIOD_MS) continue

        val committed =
          runCatching {
              runJsonTransaction("matches/${match.id}") { current ->
                if (current == null || current.optString("status", "") != "upcoming") {
                  return@runJsonTransaction null
                }
                current.put("status", "cancelled")
                current.put("cancelledAt", System.currentTimeMillis())
                current.put("cancelReason", "auto_timeout")
                current
              }
            }
            .getOrDefault(false)

        if (!committed) continue

        val players = match.joined.values.filter { it.uid.isNotBlank() }
        if (match.entryFee > 0L) {
          for (player in players) {
            runCatching {
              runNumericTransaction("users/${player.uid}/balance") { bal ->
                (bal ?: 0L) + match.entryFee
              }
              logTransaction(
                uid = player.uid,
                type = "match_refund",
                amount = match.entryFee,
                utr = "Refund: ${match.title}",
                status = "approved",
              )
            }
          }
        }
        if (players.isNotEmpty()) {
          messages.add(
            "Match \"${match.title}\" auto-cancelled. Refund sent to ${players.size} player(s)."
          )
        }
      }
      messages
    }

  private suspend fun logTransaction(
    uid: String,
    type: String,
    amount: Long,
    utr: String,
    status: String,
  ) {
    val txn =
      JSONObject().apply {
        put("uid", uid)
        put("type", type)
        put("amount", amount)
        put("utr", utr)
        put("status", status)
        put("timestamp", System.currentTimeMillis())
      }
    rtdbPost("transactions", txn.toString())
  }

  private suspend fun runNumericTransaction(path: String, transform: (Long?) -> Long?): Boolean {
    var session = ensureValidSession()
    repeat(5) {
      val url = "$dbBaseUrl/$path.json?auth=${session.idToken}"
      val getReq = Request.Builder().url(url).addHeader("X-Firebase-ETag", "true").get().build()
      val (code, etag, body) =
        client.newCall(getReq).execute().use { resp ->
          Triple(resp.code, resp.header("ETag").orEmpty(), resp.body?.string().orEmpty())
        }
      if (code == 401) {
        session = refreshSession(session)
        return@repeat
      }
      if (code !in 200..299) throw IOException("Database read failed ($code)")
      val currentVal = body.trim().takeIf { it.isNotEmpty() && it != "null" }?.toLongOrNull()
      val nextVal = transform(currentVal) ?: return false

      val putReq =
        Request.Builder()
          .url(url)
          .apply { if (etag.isNotEmpty()) addHeader("If-Match", etag) }
          .put(nextVal.toString().toRequestBody(jsonMediaType))
          .build()
      val putCode = client.newCall(putReq).execute().use { it.code }
      if (putCode in 200..299) return true
      if (putCode == 401) {
        session = refreshSession(session)
      } else if (putCode != 412) {
        throw IOException("Transaction update failed ($putCode)")
      }
    }
    return false
  }

  private suspend fun runJsonTransaction(
    path: String,
    transform: (JSONObject?) -> JSONObject?,
  ): Boolean {
    var session = ensureValidSession()
    repeat(5) {
      val url = "$dbBaseUrl/$path.json?auth=${session.idToken}"
      val getReq = Request.Builder().url(url).addHeader("X-Firebase-ETag", "true").get().build()
      val (code, etag, body) =
        client.newCall(getReq).execute().use { resp ->
          Triple(resp.code, resp.header("ETag").orEmpty(), resp.body?.string().orEmpty())
        }
      if (code == 401) {
        session = refreshSession(session)
        return@repeat
      }
      if (code !in 200..299) throw IOException("Database read failed ($code)")
      val currentObj =
        if (body.isBlank() || body.trim() == "null") null else JSONObject(body)
      val nextObj = transform(currentObj) ?: return false

      val putReq =
        Request.Builder()
          .url(url)
          .apply { if (etag.isNotEmpty()) addHeader("If-Match", etag) }
          .put(nextObj.toString().toRequestBody(jsonMediaType))
          .build()
      val putCode = client.newCall(putReq).execute().use { it.code }
      if (putCode in 200..299) return true
      if (putCode == 401) {
        session = refreshSession(session)
      } else if (putCode != 412) {
        throw IOException("Transaction update failed ($putCode)")
      }
    }
    return false
  }

  private suspend fun rtdbGet(path: String): String {
    var session = ensureValidSession()
    repeat(2) {
      val req = Request.Builder().url("$dbBaseUrl/$path.json?auth=${session.idToken}").get().build()
      client.newCall(req).execute().use { resp ->
        val body = resp.body?.string().orEmpty()
        if (resp.code == 401) {
          session = refreshSession(session)
          return@use
        }
        if (!resp.isSuccessful) throw IOException("Database error (${resp.code})")
        return body
      }
    }
    throw IOException("Unauthorized database access")
  }

  private suspend fun rtdbPut(path: String, jsonBody: String, explicitToken: String? = null) {
    val token = explicitToken ?: ensureValidSession().idToken
    val req =
      Request.Builder()
        .url("$dbBaseUrl/$path.json?auth=$token")
        .put(jsonBody.toRequestBody(jsonMediaType))
        .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) throw IOException("Database write failed (${resp.code})")
    }
  }

  private suspend fun rtdbPatch(path: String, jsonBody: String) {
    val session = ensureValidSession()
    val req =
      Request.Builder()
        .url("$dbBaseUrl/$path.json?auth=${session.idToken}")
        .patch(jsonBody.toRequestBody(jsonMediaType))
        .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) throw IOException("Database update failed (${resp.code})")
    }
  }

  private suspend fun rtdbPost(path: String, jsonBody: String): String {
    val session = ensureValidSession()
    val req =
      Request.Builder()
        .url("$dbBaseUrl/$path.json?auth=${session.idToken}")
        .post(jsonBody.toRequestBody(jsonMediaType))
        .build()
    client.newCall(req).execute().use { resp ->
      val body = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) throw IOException("Database insert failed (${resp.code})")
      return body
    }
  }

  private suspend fun rtdbDelete(path: String) {
    val session = ensureValidSession()
    val req =
      Request.Builder()
        .url("$dbBaseUrl/$path.json?auth=${session.idToken}")
        .delete()
        .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) throw IOException("Database delete failed (${resp.code})")
    }
  }

  private fun postAuthJson(url: String, payload: JSONObject): JSONObject {
    val req =
      Request.Builder().url(url).post(payload.toString().toRequestBody(jsonMediaType)).build()
    client.newCall(req).execute().use { resp ->
      val bodyStr = resp.body?.string().orEmpty()
      if (!resp.isSuccessful) {
        throw IOException(parseFirebaseError(bodyStr, "Authentication failed"))
      }
      return JSONObject(bodyStr)
    }
  }

  private fun parseFirebaseError(bodyStr: String, fallback: String): String {
    return try {
      val errObj = JSONObject(bodyStr).optJSONObject("error")
      val rawMsg = errObj?.optString("message", "").orEmpty()
      when {
        rawMsg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ||
          rawMsg.contains("INVALID_PASSWORD", ignoreCase = true) ||
          rawMsg.contains("EMAIL_NOT_FOUND", ignoreCase = true) ->
          "Invalid email or password."
        rawMsg.contains("EMAIL_EXISTS", ignoreCase = true) ->
          "An account with this email already exists."
        rawMsg.contains("WEAK_PASSWORD", ignoreCase = true) ->
          "Password must be at least 6 characters."
        rawMsg.contains("INVALID_EMAIL", ignoreCase = true) -> "Please enter a valid email address."
        rawMsg.isNotBlank() -> rawMsg.replace('_', ' ')
        else -> fallback
      }
    } catch (_: Exception) {
      fallback
    }
  }

  private fun parseMatch(id: String, obj: JSONObject): ArenaMatch {
    val joinedMap = mutableMapOf<String, JoinedPlayer>()
    val joinedRaw = obj.opt("joined")
    when (joinedRaw) {
      is JSONObject -> {
        val keys = joinedRaw.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val p = joinedRaw.optJSONObject(k) ?: continue
          joinedMap[k] =
            JoinedPlayer(
              uid = p.optString("uid", ""),
              gameName = p.optString("gameName", ""),
              gameUid = p.optString("gameUid", ""),
              at = optLongSafe(p, "at", 0L),
            )
        }
      }
      is JSONArray -> {
        for (i in 0 until joinedRaw.length()) {
          val p = joinedRaw.optJSONObject(i) ?: continue
          joinedMap[i.toString()] =
            JoinedPlayer(
              uid = p.optString("uid", ""),
              gameName = p.optString("gameName", ""),
              gameUid = p.optString("gameUid", ""),
              at = optLongSafe(p, "at", 0L),
            )
        }
      }
    }
    return ArenaMatch(
      id = id,
      title = obj.optString("title", "Untitled Match"),
      imageUrl = obj.optString("imageUrl", ""),
      status = obj.optString("status", "upcoming"),
      matchDate = obj.optString("matchDate", ""),
      matchTime = obj.optString("matchTime", ""),
      totalSlots = optIntSafe(obj, "totalSlots", 100),
      entryFee = optLongSafe(obj, "entryFee", 0L),
      prizePool = optLongSafe(obj, "prizePool", 0L),
      roomId = obj.optString("roomId", ""),
      roomPass = obj.optString("roomPass", ""),
      createdAt = optLongSafe(obj, "createdAt", 0L),
      joined = joinedMap,
    )
  }

  private fun optLongSafe(obj: JSONObject, key: String, default: Long): Long {
    if (!obj.has(key) || obj.isNull(key)) return default
    val v = obj.opt(key)
    return when (v) {
      is Number -> v.toLong()
      is String -> v.trim().toLongOrNull() ?: v.trim().toDoubleOrNull()?.toLong() ?: default
      else -> default
    }
  }

  private fun optIntSafe(obj: JSONObject, key: String, default: Int): Int {
    if (!obj.has(key) || obj.isNull(key)) return default
    val v = obj.opt(key)
    return when (v) {
      is Number -> v.toInt()
      is String -> v.trim().toIntOrNull() ?: v.trim().toDoubleOrNull()?.toInt() ?: default
      else -> default
    }
  }

  companion object {
    private const val PREFS_NAME = "tournament_arena_prefs"
    private const val KEY_UID = "auth_uid"
    private const val KEY_EMAIL = "auth_email"
    private const val KEY_ID_TOKEN = "auth_id_token"
    private const val KEY_REFRESH_TOKEN = "auth_refresh_token"
    private const val KEY_EXPIRES_AT = "auth_expires_at"
    private const val KEY_READ_NOTIFS = "read_notifs"
  }
}
