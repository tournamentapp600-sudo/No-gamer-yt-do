package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ArenaMatch
import com.example.data.MatchFilter
import com.example.data.MatchTimeUtils
import com.example.ui.components.ArenaButtonStyle
import com.example.ui.components.ArenaGradientButton
import com.example.ui.components.ArenaPanel
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderStroke as ArenaBorderColor
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletLight

@Composable
fun MatchesScreen(
  matches: List<ArenaMatch>,
  currentUid: String?,
  filter: MatchFilter,
  onFilterChange: (MatchFilter) -> Unit,
  onJoinClick: (ArenaMatch) -> Unit,
  onCopyText: (String) -> Unit,
) {
  val now = System.currentTimeMillis()
  val sortedMatches =
    remember(matches, currentUid, filter) {
      val base =
        if (filter == MatchFilter.MyMatches) {
          matches.filter { it.isJoinedBy(currentUid) }
        } else {
          matches.filter { it.status != "cancelled" }
        }
      base.sortedWith { a, b ->
        val aInfo = MatchTimeUtils.getMatchSortInfo(a, now)
        val bInfo = MatchTimeUtils.getMatchSortInfo(b, now)
        when {
          aInfo.priority != bInfo.priority -> aInfo.priority.compareTo(bInfo.priority)
          aInfo.time != bInfo.time -> aInfo.time.compareTo(bInfo.time)
          else -> b.createdAt.compareTo(a.createdAt)
        }
      }
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = CardSurface,
          border = BorderStroke(1.dp, ArenaBorderColor),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            MatchFilterButton(
              label = "🎮 ${stringResource(R.string.upcoming_tab)}",
              selected = filter == MatchFilter.Upcoming,
              onClick = { onFilterChange(MatchFilter.Upcoming) },
              modifier = Modifier.weight(1f).testTag("tab_upcoming_matches"),
            )
            MatchFilterButton(
              label = "🏆 ${stringResource(R.string.my_matches_tab)}",
              selected = filter == MatchFilter.MyMatches,
              onClick = { onFilterChange(MatchFilter.MyMatches) },
              modifier = Modifier.weight(1f).testTag("tab_my_matches"),
            )
          }
        }
      }

      if (sortedMatches.isEmpty()) {
        item {
          ArenaPanel(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 40.dp)) {
            Column(
              modifier = Modifier.fillMaxWidth(),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Filled.SportsEsports,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(34.dp),
              )
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text =
                  if (filter == MatchFilter.MyMatches) stringResource(R.string.no_my_matches)
                  else stringResource(R.string.no_upcoming_matches),
                color = TextMuted,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      } else {
        items(sortedMatches, key = { it.id }) { match ->
          MatchCard(
            match = match,
            currentUid = currentUid,
            onJoinClick = { onJoinClick(match) },
            onCopyText = onCopyText,
          )
        }
      }
    }
  }
}

@Composable
private fun MatchFilterButton(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = if (selected) ElectricViolet else Color.Transparent,
    modifier = modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
  ) {
    Text(
      text = label,
      color = if (selected) Color.White else TextMuted,
      fontSize = 13.sp,
      fontWeight = FontWeight.SemiBold,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(vertical = 11.dp, horizontal = 8.dp),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MatchCard(
  match: ArenaMatch,
  currentUid: String?,
  onJoinClick: () -> Unit,
  onCopyText: (String) -> Unit,
) {
  val isJoined = match.isJoinedBy(currentUid)
  val isCancelled = match.status == "cancelled"
  val isCompleted = match.status == "completed"
  val isLive = match.status == "live"
  val inGrace = MatchTimeUtils.isInGracePeriod(match)
  val isFull = match.isFull
  val progress = (match.joinedCount.toFloat() / match.totalSlots.coerceAtLeast(1)).coerceIn(0f, 1f)
  val formattedTime = MatchTimeUtils.formatTime12Hour(match.matchTime)

  val (badgeText, badgeBg, badgeTextColor) =
    when {
      isCancelled -> Triple("❌ Cancelled", CrimsonDanger, Color.White)
      isCompleted -> Triple("✓ Completed", TextMuted, Color.White)
      inGrace -> Triple("⏰ Time Passed", AmberWarning, Color.Black)
      isLive -> Triple("● Live", CrimsonDanger, Color.White)
      isFull && !isJoined -> Triple("🔒 FULL", CrimsonDark, Color.White)
      isJoined -> Triple("✓ Joined", EmeraldSuccess, Color.White)
      else -> Triple(match.status.ifBlank { "Upcoming" }.uppercase(), ElectricViolet, Color.White)
    }

  Surface(
    shape = RoundedCornerShape(16.dp),
    color = CardSurface,
    border = BorderStroke(1.dp, ArenaBorderColor),
    modifier = Modifier.fillMaxWidth().testTag("match_card_${match.id}"),
  ) {
    Column {
      // Hero Banner
      Box(modifier = Modifier.fillMaxWidth().height(155.dp).background(DeepIndigo)) {
        val bannerUrl =
          match.imageUrl.ifBlank { "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=500" }
        AsyncImage(
          model = bannerUrl,
          contentDescription = match.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color.Transparent, Color.Transparent, ObsidianBg.copy(alpha = 0.95f))
                )
              )
        )
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = badgeBg,
          modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
        ) {
          Text(
            text = badgeText,
            color = badgeTextColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
        Text(
          text = match.title,
          color = Color.White,
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold,
          lineHeight = 21.sp,
          modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 12.dp),
        )
      }

      // Body
      Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MetaChip(
            icon = Icons.Filled.ConfirmationNumber,
            label = "Entry:",
            value = "₹${match.entryFee}",
          )
          MetaChip(
            icon = Icons.Filled.EmojiEvents,
            iconTint = AmberWarning,
            label = "Prize:",
            value = "₹${match.prizePool}",
          )
          MetaChip(
            icon = Icons.Filled.Schedule,
            label = "",
            value = formattedTime,
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Slots Progress
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row {
            Text(text = "Joined: ", fontSize = 11.sp, color = TextMuted, fontWeight = FontWeight.SemiBold)
            Text(
              text = "${match.joinedCount}",
              fontSize = 11.sp,
              color = if (isFull) CrimsonDanger else VioletLight,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "/${match.totalSlots}",
              fontSize = 11.sp,
              color = TextMuted,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Text(
            text = if (isFull) "🔒 FULL" else "${match.slotsLeft} slots left",
            fontSize = 11.sp,
            color = if (isFull) CrimsonDanger else TextMuted,
            fontWeight = if (isFull) FontWeight.Bold else FontWeight.SemiBold,
          )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(7.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(CardSurfaceElevated)
        ) {
          val fillBrush =
            if (isFull) Brush.horizontalGradient(listOf(CrimsonDanger, CrimsonDark))
            else Brush.horizontalGradient(listOf(ElectricViolet, VioletLight))
          Box(
            modifier =
              Modifier.fillMaxWidth(progress)
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(fillBrush)
          )
        }

        // Room ID / Pass for Joined Players
        if (isJoined && !isCancelled && !isCompleted) {
          Spacer(modifier = Modifier.height(12.dp))
          if (match.roomId.isNotBlank() && match.roomPass.isNotBlank()) {
            RoomCredentialBox(
              label = "Room ID",
              value = match.roomId,
              onCopy = { onCopyText(match.roomId) },
            )
            Spacer(modifier = Modifier.height(8.dp))
            RoomCredentialBox(
              label = "Password",
              value = match.roomPass,
              onCopy = { onCopyText(match.roomPass) },
            )
          } else {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = AmberWarning.copy(alpha = 0.08f),
              border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.6f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Schedule,
                  contentDescription = null,
                  tint = AmberWarning,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = stringResource(R.string.room_pending_note),
                  color = AmberWarning,
                  fontSize = 12.sp,
                )
              }
            }
          }
        }

        // Cancelled Refund Banner
        if (isCancelled && isJoined) {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = CrimsonDanger.copy(alpha = 0.1f),
            border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Filled.Replay,
                contentDescription = null,
                tint = CrimsonDanger,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = stringResource(R.string.match_cancelled),
                color = CrimsonDanger,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "₹${match.entryFee} refunded to your wallet",
                color = EmeraldSuccess,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }

        // Full Notice
        if (isFull && !isJoined && !isCancelled && !isCompleted) {
          Spacer(modifier = Modifier.height(10.dp))
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = CrimsonDanger.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, CrimsonDanger.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = CrimsonDanger,
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.size(8.dp))
              Text(
                text = "Match Full — All ${match.totalSlots} slots are booked",
                color = CrimsonDanger,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        // Join Button
        if (!isJoined && !isCancelled && !isCompleted && !isFull) {
          Spacer(modifier = Modifier.height(12.dp))
          ArenaGradientButton(
            text = stringResource(R.string.join_now),
            onClick = onJoinClick,
            style = ArenaButtonStyle.Primary,
            icon = Icons.Filled.Bolt,
            modifier = Modifier.testTag("join_match_btn_${match.id}"),
          )
        }
      }
    }
  }
}

@Composable
private fun MetaChip(
  icon: ImageVector,
  label: String,
  value: String,
  iconTint: Color = VioletLight,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = CardSurfaceElevated,
    border = BorderStroke(1.dp, ArenaBorderColor),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(13.dp),
      )
      if (label.isNotEmpty()) {
        Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
      }
      Text(text = value, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
  }
}

@Composable
private fun RoomCredentialBox(label: String, value: String, onCopy: () -> Unit) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = ElectricViolet.copy(alpha = 0.09f),
    border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(text = label, color = TextMuted, fontSize = 11.sp)
        Text(
          text = value,
          color = VioletLight,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.5.sp,
        )
      }
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(ElectricViolet)
            .clickable(onClick = onCopy),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.ContentCopy,
          contentDescription = "Copy $label",
          tint = Color.White,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}
