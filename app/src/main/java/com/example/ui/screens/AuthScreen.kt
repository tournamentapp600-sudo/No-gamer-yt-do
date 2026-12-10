package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.ArenaButtonStyle
import com.example.ui.components.ArenaFieldLabel
import com.example.ui.components.ArenaGradientButton
import com.example.ui.components.ArenaTextField
import com.example.ui.theme.BorderStroke as ArenaBorderColor
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletLight

@Composable
fun AuthScreen(
  logoUrl: String,
  busy: Boolean,
  onLogin: (String, String) -> Unit,
  onOpenRegister: () -> Unit,
) {
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(ObsidianBg)
        .drawBehind {
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(ElectricViolet.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(size.width * 0.2f, 0f),
                radius = size.width * 0.8f,
              )
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(CyanAccent.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height),
                radius = size.width * 0.7f,
              )
          )
        }
        .safeDrawingPadding()
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = CardSurface.copy(alpha = 0.94f),
      border = BorderStroke(1.dp, ArenaBorderColor),
      shadowElevation = 18.dp,
      modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = DeepIndigo,
          border = BorderStroke(2.dp, ElectricViolet),
          modifier = Modifier.size(72.dp),
        ) {
          if (logoUrl.isNotBlank()) {
            AsyncImage(
              model = logoUrl,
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
                modifier = Modifier.size(36.dp),
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
          text = stringResource(R.string.welcome_back),
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = stringResource(R.string.sign_in_subtitle),
          fontSize = 13.sp,
          color = TextMuted,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(modifier = Modifier.fillMaxWidth()) {
          ArenaFieldLabel(stringResource(R.string.email_label))
          ArenaTextField(
            value = email,
            onValueChange = { email = it },
            placeholder = stringResource(R.string.email_placeholder),
            keyboardType = KeyboardType.Email,
            modifier = Modifier.testTag("login_email_input"),
          )
          Spacer(modifier = Modifier.height(14.dp))
          ArenaFieldLabel(stringResource(R.string.password_label))
          ArenaTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = "••••••••",
            isPassword = true,
            keyboardType = KeyboardType.Password,
            modifier = Modifier.testTag("login_password_input"),
          )
        }

        Spacer(modifier = Modifier.height(18.dp))

        ArenaGradientButton(
          text = stringResource(R.string.sign_in),
          onClick = { onLogin(email, password) },
          style = ArenaButtonStyle.Primary,
          icon = Icons.AutoMirrored.Filled.Login,
          loading = busy,
          modifier = Modifier.testTag("login_submit_button"),
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Text(
            text = "${stringResource(R.string.new_here)} ",
            fontSize = 12.sp,
            color = TextMuted,
          )
          Text(
            text = stringResource(R.string.create_account),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = VioletLight,
            modifier =
              Modifier.clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onOpenRegister)
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .testTag("open_register_button"),
          )
        }
      }
    }
  }
}
