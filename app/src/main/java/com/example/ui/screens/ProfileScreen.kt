package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppSettings
import com.example.ui.components.ArenaButtonStyle
import com.example.ui.components.ArenaGradientButton
import com.example.ui.components.ArenaPanel
import com.example.ui.components.ArenaPanelHeader
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GmailRed
import com.example.ui.theme.InstaEnd
import com.example.ui.theme.InstaMid
import com.example.ui.theme.InstaStart
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletLight
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.YouTubeRed

@Composable
fun ProfileScreen(
  email: String,
  balance: Long,
  settings: AppSettings,
  onLogout: () -> Unit,
  onShowError: (String) -> Unit,
) {
  val context = LocalContext.current

  fun launchUrl(url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        context.startActivity(intent)
      }
      .onFailure { onShowError("No app available to open link.") }
  }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        ArenaPanel(contentPadding = PaddingValues(horizontal = 18.dp, vertical = 26.dp)) {
          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Box(
              modifier =
                Modifier.size(80.dp)
                  .clip(CircleShape)
                  .background(Brush.linearGradient(listOf(ElectricViolet, VioletLight))),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(36.dp),
              )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = email.ifBlank { "User" },
              color = TextPrimary,
              fontSize = 15.sp,
              fontWeight = FontWeight.SemiBold,
              textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row {
              Text(text = "Wallet: ", color = TextMuted, fontSize = 13.sp)
              Text(
                text = "₹$balance",
                color = VioletLight,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
              )
            }
            Spacer(modifier = Modifier.height(16.dp))
            ArenaGradientButton(
              text = stringResource(R.string.logout),
              onClick = onLogout,
              style = ArenaButtonStyle.Danger,
              icon = Icons.AutoMirrored.Filled.Logout,
              modifier = Modifier.width(150.dp).testTag("logout_button"),
            )
          }
        }
      }

      val hasSupportLinks =
        settings.whatsapp.isNotBlank() ||
          settings.email.isNotBlank() ||
          settings.instagram.isNotBlank() ||
          settings.youtube.isNotBlank()

      if (hasSupportLinks) {
        item {
          ArenaPanel {
            ArenaPanelHeader(
              title = stringResource(R.string.help_support),
              icon = Icons.Filled.HeadsetMic,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              if (settings.whatsapp.isNotBlank() || settings.email.isNotBlank()) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  if (settings.whatsapp.isNotBlank()) {
                    SupportButton(
                      label = "WhatsApp",
                      icon = Icons.AutoMirrored.Filled.Chat,
                      brush = Brush.linearGradient(listOf(WhatsAppGreen, WhatsAppGreen)),
                      contentColor = Color.Black,
                      modifier = Modifier.weight(1f),
                      onClick = { launchUrl("https://wa.me/${settings.whatsapp}") },
                    )
                  }
                  if (settings.email.isNotBlank()) {
                    SupportButton(
                      label = "Email",
                      icon = Icons.Filled.Email,
                      brush = Brush.linearGradient(listOf(GmailRed, GmailRed)),
                      contentColor = Color.White,
                      modifier = Modifier.weight(1f),
                      onClick = { launchUrl("mailto:${settings.email}") },
                    )
                  }
                }
              }
              if (settings.instagram.isNotBlank() || settings.youtube.isNotBlank()) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  if (settings.instagram.isNotBlank()) {
                    SupportButton(
                      label = "Instagram",
                      icon = Icons.Filled.PhotoCamera,
                      brush = Brush.linearGradient(listOf(InstaStart, InstaMid, InstaEnd)),
                      contentColor = Color.White,
                      modifier = Modifier.weight(1f),
                      onClick = { launchUrl(settings.instagram) },
                    )
                  }
                  if (settings.youtube.isNotBlank()) {
                    SupportButton(
                      label = "YouTube",
                      icon = Icons.Filled.PlayCircle,
                      brush = Brush.linearGradient(listOf(YouTubeRed, YouTubeRed)),
                      contentColor = Color.White,
                      modifier = Modifier.weight(1f),
                      onClick = { launchUrl(settings.youtube) },
                    )
                  }
                }
              }
            }
          }
        }
      }

      item {
        ArenaPanel {
          ArenaPanelHeader(
            title = stringResource(R.string.about_us),
            icon = Icons.Filled.Info,
          )
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = settings.description,
            color = TextMuted,
            fontSize = 13.sp,
            lineHeight = 20.sp,
          )
        }
      }
    }
  }
}

@Composable
private fun SupportButton(
  label: String,
  icon: ImageVector,
  brush: Brush,
  contentColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(brush)
        .clickable(onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        color = contentColor,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}
