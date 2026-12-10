package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppSettings
import com.example.data.ArenaTransaction
import com.example.data.MatchTimeUtils
import com.example.ui.components.ArenaButtonStyle
import com.example.ui.components.ArenaFieldLabel
import com.example.ui.components.ArenaGradientButton
import com.example.ui.components.ArenaPanel
import com.example.ui.components.ArenaPanelHeader
import com.example.ui.components.ArenaTextField
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.BorderStroke as ArenaBorderColor
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepIndigo
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VioletLight
import com.example.ui.theme.VividPurple
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun WalletScreen(
  balance: Long,
  settings: AppSettings,
  transactions: List<ArenaTransaction>,
  busy: Boolean,
  onRedeemCode: (String, () -> Unit) -> Unit,
  onOpenQrModal: (String) -> Unit,
  onSubmitDeposit: (String, String, () -> Unit) -> Unit,
  onSubmitWithdraw: (String, String, () -> Unit) -> Unit,
) {
  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()

  var redeemInput by remember { mutableStateOf("") }
  var depositAmt by remember { mutableStateOf("") }
  var depositUtr by remember { mutableStateOf("") }
  var withdrawAmt by remember { mutableStateOf("") }
  var withdrawUpi by remember { mutableStateOf("") }

  val numFmt = remember { NumberFormat.getIntegerInstance(Locale("en", "IN")) }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      state = listState,
      modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Balance Card
      item {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color.Transparent,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.linearGradient(listOf(DeepIndigo, RoyalPurple, VividPurple))
                )
                .padding(22.dp)
          ) {
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
              ) {
                Column {
                  Text(
                    text = stringResource(R.string.available_balance).uppercase(),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.sp,
                  )
                  Spacer(modifier = Modifier.height(6.dp))
                  Text(
                    text = "₹$balance",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    modifier = Modifier.testTag("wallet_balance_text"),
                  )
                }
                Box(
                  modifier =
                    Modifier.size(44.dp)
                      .clip(RoundedCornerShape(12.dp))
                      .background(Color.White.copy(alpha = 0.16f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                  )
                }
              }

              Spacer(modifier = Modifier.height(16.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                WalletQuickAction(
                  icon = Icons.Filled.Add,
                  label = stringResource(R.string.add_money),
                  modifier = Modifier.weight(1f).testTag("quick_add_money_btn"),
                  onClick = { scope.launch { listState.animateScrollToItem(2) } },
                )
                WalletQuickAction(
                  icon = Icons.Filled.FileUpload,
                  label = stringResource(R.string.withdraw),
                  modifier = Modifier.weight(1f).testTag("quick_withdraw_btn"),
                  onClick = { scope.launch { listState.animateScrollToItem(3) } },
                )
                WalletQuickAction(
                  icon = Icons.Filled.CardGiftcard,
                  label = stringResource(R.string.redeem),
                  modifier = Modifier.weight(1f).testTag("quick_redeem_btn"),
                  onClick = { scope.launch { listState.animateScrollToItem(1) } },
                )
              }
            }
          }
        }
      }

      // Redeem Code Card
      item {
        ArenaPanel {
          ArenaPanelHeader(
            title = stringResource(R.string.redeem_code_title),
            icon = Icons.Filled.ConfirmationNumber,
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = stringResource(R.string.redeem_code_hint),
            fontSize = 12.sp,
            color = TextMuted,
          )
          Spacer(modifier = Modifier.height(12.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            ArenaTextField(
              value = redeemInput,
              onValueChange = { redeemInput = it.uppercase() },
              placeholder = stringResource(R.string.enter_code_placeholder),
              modifier = Modifier.weight(1f).testTag("redeem_code_input"),
            )
            ArenaGradientButton(
              text = stringResource(R.string.apply),
              onClick = { onRedeemCode(redeemInput) { redeemInput = "" } },
              style = ArenaButtonStyle.Warning,
              enabled = !busy,
              modifier = Modifier.width(104.dp).testTag("redeem_apply_button"),
            )
          }
        }
      }

      // Add Funds Card
      item {
        ArenaPanel {
          ArenaPanelHeader(
            title = stringResource(R.string.add_funds_title),
            icon = Icons.Filled.AddCircle,
            iconTint = EmeraldSuccess,
          )
          Spacer(modifier = Modifier.height(14.dp))
          ArenaFieldLabel(stringResource(R.string.amount_label))
          ArenaTextField(
            value = depositAmt,
            onValueChange = { depositAmt = it.filter { ch -> ch.isDigit() } },
            placeholder = "e.g. 500",
            keyboardType = KeyboardType.Number,
            modifier = Modifier.testTag("deposit_amount_input"),
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text =
              "Min ₹${numFmt.format(settings.minDeposit)} - Max ₹${numFmt.format(settings.maxDeposit)}",
            fontSize = 11.sp,
            color = TextMuted,
          )
          Spacer(modifier = Modifier.height(10.dp))
          ArenaGradientButton(
            text = stringResource(R.string.pay_show_qr),
            onClick = { onOpenQrModal(depositAmt) },
            style = ArenaButtonStyle.Warning,
            icon = Icons.Filled.QrCode2,
            modifier = Modifier.testTag("show_qr_button"),
          )
          HorizontalDivider(color = ArenaBorderColor, modifier = Modifier.padding(vertical = 16.dp))
          Text(
            text = stringResource(R.string.utr_hint),
            fontSize = 12.sp,
            color = TextMuted,
          )
          Spacer(modifier = Modifier.height(8.dp))
          ArenaTextField(
            value = depositUtr,
            onValueChange = { depositUtr = it },
            placeholder = stringResource(R.string.utr_placeholder),
            modifier = Modifier.testTag("deposit_utr_input"),
          )
          Spacer(modifier = Modifier.height(12.dp))
          ArenaGradientButton(
            text = stringResource(R.string.submit_deposit),
            onClick = {
              onSubmitDeposit(depositAmt, depositUtr) {
                depositAmt = ""
                depositUtr = ""
              }
            },
            style = ArenaButtonStyle.Primary,
            icon = Icons.AutoMirrored.Filled.Send,
            enabled = !busy,
            modifier = Modifier.testTag("submit_deposit_button"),
          )
        }
      }

      // Withdraw Funds Card
      item {
        ArenaPanel {
          ArenaPanelHeader(
            title = stringResource(R.string.withdraw_funds_title),
            icon = Icons.Filled.FileUpload,
            iconTint = CrimsonDanger,
          )
          Spacer(modifier = Modifier.height(14.dp))
          ArenaFieldLabel(stringResource(R.string.amount_label))
          ArenaTextField(
            value = withdrawAmt,
            onValueChange = { withdrawAmt = it.filter { ch -> ch.isDigit() } },
            placeholder = "Enter amount",
            keyboardType = KeyboardType.Number,
            modifier = Modifier.testTag("withdraw_amount_input"),
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text =
              "Min ₹${numFmt.format(settings.minWithdraw)} - Max ₹${numFmt.format(settings.maxWithdraw)}",
            fontSize = 11.sp,
            color = TextMuted,
          )
          Spacer(modifier = Modifier.height(12.dp))
          ArenaFieldLabel(stringResource(R.string.your_upi_id))
          ArenaTextField(
            value = withdrawUpi,
            onValueChange = { withdrawUpi = it },
            placeholder = stringResource(R.string.upi_placeholder),
            modifier = Modifier.testTag("withdraw_upi_input"),
          )
          Spacer(modifier = Modifier.height(14.dp))
          ArenaGradientButton(
            text = stringResource(R.string.request_withdrawal),
            onClick = {
              onSubmitWithdraw(withdrawAmt, withdrawUpi) {
                withdrawAmt = ""
                withdrawUpi = ""
              }
            },
            style = ArenaButtonStyle.Danger,
            icon = Icons.Filled.CurrencyExchange,
            enabled = !busy,
            modifier = Modifier.testTag("submit_withdraw_button"),
          )
        }
      }

      // Recent Transactions Card
      item {
        ArenaPanel {
          ArenaPanelHeader(
            title = stringResource(R.string.recent_transactions),
            icon = Icons.Filled.History,
          )
          Spacer(modifier = Modifier.height(10.dp))
          val recent = transactions.take(5)
          if (recent.isEmpty()) {
            Text(
              text = stringResource(R.string.no_transactions),
              color = TextMuted,
              fontSize = 13.sp,
              textAlign = TextAlign.Center,
              modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
            )
          } else {
            recent.forEachIndexed { idx, txn ->
              TransactionRow(txn = txn)
              if (idx < recent.lastIndex) {
                HorizontalDivider(color = ArenaBorderColor)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WalletQuickAction(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = Color.White.copy(alpha = 0.13f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
    modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = Color.White,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun TransactionRow(txn: ArenaTransaction) {
  val statusColor =
    when (txn.status) {
      "approved" -> EmeraldSuccess
      "rejected" -> CrimsonDanger
      else -> AmberWarning
    }
  val (icon, iconTint) =
    when (txn.type) {
      "withdraw" -> Icons.Filled.ArrowUpward to CrimsonDanger
      "match_join" -> Icons.Filled.SportsEsports to VioletLight
      "match_refund" -> Icons.Filled.Replay to CrimsonDanger
      "redeem" -> Icons.Filled.CardGiftcard to AmberWarning
      "prize_win" -> Icons.Filled.EmojiEvents to CyanAccent
      else -> Icons.Filled.ArrowDownward to EmeraldSuccess
    }

  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(iconTint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(16.dp),
        )
      }
      Column {
        Text(
          text = txn.type.replace('_', ' ').replaceFirstChar { it.uppercase() },
          color = TextPrimary,
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = MatchTimeUtils.formatTimestamp(txn.timestamp),
          color = TextMuted,
          fontSize = 10.sp,
        )
      }
    }
    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = "₹${txn.amount}",
        color = statusColor,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = txn.status.replaceFirstChar { it.uppercase() },
        color = statusColor,
        fontSize = 10.sp,
      )
    }
  }
}
