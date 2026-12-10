package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ArenaMatch
import com.example.data.ArenaNotification
import com.example.data.MatchTimeUtils
import com.example.ui.ToastMessage
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderStroke as ArenaBorderColor
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CardSurfaceElevated
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.CrimsonDark
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPlaceholder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletLight

@Composable
fun ArenaPanel(
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = PaddingValues(18.dp),
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = CardSurface,
    border = BorderStroke(1.dp, ArenaBorderColor),
  ) {
    Column(modifier = Modifier.padding(contentPadding), content = content)
  }
}

@Composable
fun ArenaPanelHeader(
  title: String,
  icon: ImageVector,
  iconTint: Color = ElectricViolet,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size(18.dp),
    )
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = TextPrimary,
      fontWeight = FontWeight.SemiBold,
    )
  }
}

@Composable
fun ArenaFieldLabel(text: String) {
  Text(
    text = text.uppercase(),
    style = MaterialTheme.typography.labelMedium,
    color = TextMuted,
    modifier = Modifier.padding(bottom = 6.dp),
  )
}

@Composable
fun ArenaTextField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
  keyboardType: KeyboardType = KeyboardType.Text,
  isPassword: Boolean = false,
  singleLine: Boolean = true,
) {
  var passwordVisible by remember { mutableStateOf(false) }

  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier.fillMaxWidth(),
    singleLine = singleLine,
    placeholder = { Text(text = placeholder, color = TextPlaceholder, fontSize = 14.sp) },
    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    visualTransformation =
      if (isPassword && !passwordVisible) PasswordVisualTransformation()
      else VisualTransformation.None,
    trailingIcon =
      if (isPassword) {
        {
          IconButton(onClick = { passwordVisible = !passwordVisible }) {
            Icon(
              imageVector =
                if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
              contentDescription = if (passwordVisible) "Hide password" else "Show password",
              tint = TextMuted,
            )
          }
        }
      } else null,
    shape = RoundedCornerShape(12.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedContainerColor = CardSurfaceElevated,
        unfocusedContainerColor = CardSurfaceElevated,
        focusedBorderColor = ElectricViolet,
        unfocusedBorderColor = ArenaBorderColor,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = VioletLight,
      ),
  )
}

enum class ArenaButtonStyle {
  Primary,
  Success,
  Danger,
  Warning,
}

@Composable
fun ArenaGradientButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  style: ArenaButtonStyle = ArenaButtonStyle.Primary,
  icon: ImageVector? = null,
  enabled: Boolean = true,
  loading: Boolean = false,
) {
  val brush =
    when (style) {
      ArenaButtonStyle.Primary -> Brush.linearGradient(listOf(ElectricViolet, VioletLight))
      ArenaButtonStyle.Success -> Brush.linearGradient(listOf(EmeraldSuccess, EmeraldDark))
      ArenaButtonStyle.Danger -> Brush.linearGradient(listOf(CrimsonDanger, CrimsonDark))
      ArenaButtonStyle.Warning -> Brush.linearGradient(listOf(AmberWarning, AmberDark))
    }

  Button(
    onClick = onClick,
    enabled = enabled && !loading,
    modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
    shape = RoundedCornerShape(12.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        contentColor = Color.White,
        disabledContentColor = Color.White.copy(alpha = 0.65f),
      ),
    contentPadding = PaddingValues(0.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .heightIn(min = 48.dp)
          .background(brush = brush, alpha = if (enabled && !loading) 1f else 0.55f)
          .padding(horizontal = 16.dp, vertical = 12.dp),
      contentAlignment = Alignment.Center,
    ) {
      if (loading) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          color = Color.White,
          strokeWidth = 2.dp,
        )
      } else {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (icon != null) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
          Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
          )
        }
      }
    }
  }
}

@Composable
fun ArenaToastOverlay(toast: ToastMessage?, modifier: Modifier = Modifier) {
  AnimatedVisibility(
    visible = toast != null,
    enter = fadeIn() + slideInVertically { it / 2 },
    exit = fadeOut() + slideOutVertically { it / 2 },
    modifier = modifier,
  ) {
    if (toast != null) {
      val accent = if (toast.isError) CrimsonDanger else EmeraldSuccess
      Surface(
        shape = RoundedCornerShape(30.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, accent),
        shadowElevation = 10.dp,
        modifier = Modifier.padding(horizontal = 20.dp),
      ) {
        Text(
          text = toast.text,
          color = accent,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
      }
    }
  }
}

@Composable
fun ArenaDialogShell(
  title: String,
  onDismiss: () -> Unit,
  content: @Composable ColumnScope.() -> Unit,
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = CardSurface,
      border = BorderStroke(1.dp, ArenaBorderColor),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
          )
          Box(
            modifier =
              Modifier.size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CardSurfaceElevated)
                .border(1.dp, ArenaBorderColor, RoundedCornerShape(10.dp))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = stringResource(R.string.close),
              tint = TextPrimary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
        Spacer(modifier = Modifier.height(14.dp))
        content()
      }
    }
  }
}

@Composable
fun RegisterDialog(
  busy: Boolean,
  onDismiss: () -> Unit,
  onCreateAccount: (String, String) -> Unit,
) {
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }

  ArenaDialogShell(title = stringResource(R.string.create_account), onDismiss = onDismiss) {
    Text(
      text = "Create your Tournament Arena account to join matches and manage winnings.",
      fontSize = 12.sp,
      color = TextMuted,
    )
    Spacer(modifier = Modifier.height(14.dp))
    ArenaFieldLabel(stringResource(R.string.email_label))
    ArenaTextField(
      value = email,
      onValueChange = { email = it },
      placeholder = stringResource(R.string.email_placeholder),
      keyboardType = KeyboardType.Email,
      modifier = Modifier.testTag("register_email_input"),
    )
    Spacer(modifier = Modifier.height(12.dp))
    ArenaFieldLabel(stringResource(R.string.password_label))
    ArenaTextField(
      value = password,
      onValueChange = { password = it },
      placeholder = "Min 6 characters",
      isPassword = true,
      keyboardType = KeyboardType.Password,
      modifier = Modifier.testTag("register_password_input"),
    )
    Spacer(modifier = Modifier.height(16.dp))
    ArenaGradientButton(
      text = stringResource(R.string.create_account),
      onClick = { onCreateAccount(email, password) },
      loading = busy,
      icon = Icons.Filled.Check,
      modifier = Modifier.testTag("register_submit_button"),
    )
  }
}

@Composable
fun NotificationsDialog(
  notifications: List<ArenaNotification>,
  onDismiss: () -> Unit,
) {
  ArenaDialogShell(title = "🔔 ${stringResource(R.string.notifications_title)}", onDismiss = onDismiss) {
    if (notifications.isEmpty()) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          imageVector = Icons.Filled.NotificationsOff,
          contentDescription = null,
          tint = TextMuted.copy(alpha = 0.6f),
          modifier = Modifier.size(30.dp),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = stringResource(R.string.no_notifications),
          color = TextMuted,
          fontSize = 13.sp,
          textAlign = TextAlign.Center,
        )
      }
    } else {
      notifications.forEachIndexed { idx, notif ->
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
          Text(
            text = notif.title,
            color = VioletLight,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = notif.message,
            color = TextMuted,
            fontSize = 12.sp,
            lineHeight = 18.sp,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = MatchTimeUtils.formatTimestamp(notif.timestamp),
            color = TextPlaceholder,
            fontSize = 10.sp,
          )
        }
        if (idx < notifications.lastIndex) {
          HorizontalDivider(color = ArenaBorderColor)
        }
      }
    }
    HorizontalDivider(color = ArenaBorderColor, modifier = Modifier.padding(vertical = 10.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Filled.Schedule,
        contentDescription = null,
        tint = TextMuted,
        modifier = Modifier.size(13.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = stringResource(R.string.notifications_ttl_note),
        color = TextMuted,
        fontSize = 11.sp,
      )
    }
  }
}

@Composable
fun QrPaymentDialog(
  amount: Long,
  qrCodeUrl: String,
  upiId: String,
  onCopyUpi: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  ArenaDialogShell(title = "Scan & Pay ₹$amount", onDismiss = onDismiss) {
    Box(
      modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(2.dp, ArenaBorderColor),
        modifier = Modifier.size(220.dp),
      ) {
        if (qrCodeUrl.isNotBlank()) {
          AsyncImage(
            model = qrCodeUrl,
            contentDescription = "UPI QR Code",
            contentScale = ContentScale.Fit,
            modifier = Modifier.padding(8.dp),
          )
        } else {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "QR Not Set",
              color = Color.DarkGray,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
    Spacer(modifier = Modifier.height(10.dp))
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = CardSurfaceElevated,
      border = BorderStroke(1.dp, ArenaBorderColor),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
          Text(text = "UPI: ", color = TextMuted, fontSize = 12.sp)
          Text(
            text = upiId.ifBlank { "Not Set" },
            color = VioletLight,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
          )
        }
        IconButton(
          onClick = { onCopyUpi(upiId) },
          modifier = Modifier.testTag("copy_qr_upi_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = "Copy UPI ID",
            tint = VioletLight,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(12.dp))
    Text(
      text = stringResource(R.string.qr_payment_note),
      color = TextMuted,
      fontSize = 12.sp,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(14.dp))
    ArenaGradientButton(
      text = stringResource(R.string.close),
      onClick = onDismiss,
      style = ArenaButtonStyle.Danger,
      modifier = Modifier.testTag("close_qr_modal_button"),
    )
  }
}

@Composable
fun JoinMatchDialog(
  match: ArenaMatch,
  submitting: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (String, String) -> Unit,
) {
  var gameName by remember(match.id) { mutableStateOf("") }
  var gameUid by remember(match.id) { mutableStateOf("") }

  ArenaDialogShell(title = "Join: ${match.title}", onDismiss = onDismiss) {
    Text(
      text = stringResource(R.string.join_match_desc),
      fontSize = 12.sp,
      color = TextMuted,
    )
    Spacer(modifier = Modifier.height(14.dp))
    ArenaFieldLabel(stringResource(R.string.game_name_label))
    ArenaTextField(
      value = gameName,
      onValueChange = { gameName = it },
      placeholder = stringResource(R.string.game_name_placeholder),
      modifier = Modifier.testTag("join_game_name_input"),
    )
    Spacer(modifier = Modifier.height(12.dp))
    ArenaFieldLabel(stringResource(R.string.game_uid_label))
    ArenaTextField(
      value = gameUid,
      onValueChange = { gameUid = it },
      placeholder = stringResource(R.string.game_uid_placeholder),
      modifier = Modifier.testTag("join_game_uid_input"),
    )
    Spacer(modifier = Modifier.height(16.dp))
    ArenaGradientButton(
      text = "Confirm & Pay ₹${match.entryFee}",
      onClick = { onConfirm(gameName, gameUid) },
      loading = submitting,
      enabled = !submitting,
      icon = Icons.Filled.Check,
      modifier = Modifier.testTag("confirm_join_match_button"),
    )
  }
}
