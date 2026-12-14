package com.echoesofchoice.app.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@Composable
fun AuthScreen(
  isLoading: Boolean,
  errorMessage: String?,
  infoMessage: String?,
  onSignIn: (String, String) -> Unit,
  onSignUp: (String, String) -> Unit,
  onForgotPassword: (String) -> Unit,
  onGoogleSignIn: () -> Unit,
  onClearMessages: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.14f)
  var isCreatingAccount by remember { mutableStateOf(false) }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  val passwordFocusRequester = remember { FocusRequester() }

  val trimmedEmail = email.trim()
  val isEmailValid = trimmedEmail.contains("@") && trimmedEmail.contains(".") && !trimmedEmail.contains(" ")
  val isPasswordValid = password.length >= 6
  val canSubmitEmail = !isLoading && isEmailValid && isPasswordValid

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 18.dp),
    verticalArrangement = Arrangement.spacedBy(26.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.Start,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Browse Library",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
        modifier = Modifier
          .clickable(enabled = !isLoading, onClick = onBack)
          .padding(vertical = 6.dp, horizontal = 2.dp),
      )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = "Echoes of Choice",
        style = EchoesType.titleSerif.copy(fontSize = 30.sp, lineHeight = 36.sp),
        color = palette.ink,
      )
      Text(
        text = if (isCreatingAccount) {
          "Create an account to save your worlds and ink across devices."
        } else {
          "Sign in to sync your stories and ink across devices."
        },
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = palette.inkMuted,
      )
    }

    // 1. Google Sign-In First (1 tap for most testers)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(palette.card)
        .border(1.dp, hairline, RoundedCornerShape(12.dp))
        .clickable(enabled = !isLoading) {
          onClearMessages()
          onGoogleSignIn()
        }
        .padding(vertical = 15.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "Continue with Google",
        fontSize = 15.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.ink,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      HorizontalDivider(modifier = Modifier.weight(1f), color = hairline)
      Text(text = "or with email", fontSize = 12.5.sp, color = palette.inkMuted)
      HorizontalDivider(modifier = Modifier.weight(1f), color = hairline)
    }

    // 2. Email & Password
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Email", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = palette.inkMuted)
        Box(modifier = Modifier.fillMaxWidth()) {
          if (email.isEmpty()) {
            Text("you@example.com", fontSize = 16.sp, color = palette.inkMuted.copy(alpha = 0.55f))
          }
          BasicTextField(
            value = email,
            onValueChange = {
              email = it
              if (errorMessage != null || infoMessage != null) onClearMessages()
            },
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Email,
              imeAction = ImeAction.Next,
            ),
            keyboardActions = KeyboardActions(
              onNext = { passwordFocusRequester.requestFocus() },
            ),
            textStyle = TextStyle(fontSize = 16.sp, color = palette.ink),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier.fillMaxWidth(),
          )
        }
        HorizontalDivider(color = palette.ink.copy(alpha = 0.18f))
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Password", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = palette.inkMuted)
          if (password.isNotEmpty()) {
            Text(
              text = if (showPassword) "Hide" else "Show",
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Medium,
              color = palette.accent,
              modifier = Modifier
                .clickable { showPassword = !showPassword }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            )
          }
        }
        Box(modifier = Modifier.fillMaxWidth()) {
          if (password.isEmpty()) {
            Text("At least 6 characters", fontSize = 16.sp, color = palette.inkMuted.copy(alpha = 0.55f))
          }
          BasicTextField(
            value = password,
            onValueChange = {
              password = it
              if (errorMessage != null || infoMessage != null) onClearMessages()
            },
            singleLine = true,
            enabled = !isLoading,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Password,
              imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
              onDone = {
                if (canSubmitEmail) {
                  if (isCreatingAccount) onSignUp(trimmedEmail, password) else onSignIn(trimmedEmail, password)
                }
              },
            ),
            textStyle = TextStyle(fontSize = 16.sp, color = palette.ink),
            cursorBrush = SolidColor(palette.accent),
            modifier = Modifier
              .fillMaxWidth()
              .focusRequester(passwordFocusRequester),
          )
        }
        HorizontalDivider(color = palette.ink.copy(alpha = 0.18f))

        if (!isCreatingAccount) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            Text(
              text = "Forgot password?",
              fontSize = 12.5.sp,
              fontWeight = FontWeight.Medium,
              color = if (isEmailValid) palette.accent else palette.inkMuted,
              modifier = Modifier
                .clickable(enabled = !isLoading) { onForgotPassword(trimmedEmail) }
                .padding(vertical = 4.dp),
            )
          }
        }
      }

      if (trimmedEmail.isNotEmpty() && !isEmailValid && errorMessage.isNullOrBlank()) {
        Text(
          text = "Enter a valid email address.",
          fontSize = 12.5.sp,
          color = palette.inkMuted,
        )
      } else if (password.isNotEmpty() && !isPasswordValid && errorMessage.isNullOrBlank()) {
        Text(
          text = "Password must be at least 6 characters.",
          fontSize = 12.5.sp,
          color = palette.inkMuted,
        )
      }

      if (!errorMessage.isNullOrBlank()) {
        Text(text = errorMessage, fontSize = 13.5.sp, lineHeight = 19.sp, color = palette.accent)
      }
      if (!infoMessage.isNullOrBlank()) {
        Text(text = infoMessage, fontSize = 13.5.sp, lineHeight = 19.sp, color = palette.ink)
      }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(if (canSubmitEmail) palette.accent else palette.cardMuted)
          .clickable(enabled = canSubmitEmail) {
            if (isCreatingAccount) onSignUp(trimmedEmail, password) else onSignIn(trimmedEmail, password)
          }
          .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = when {
            isLoading -> "Please wait..."
            isCreatingAccount -> "Create Account"
            else -> "Sign In"
          },
          fontSize = 15.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (canSubmitEmail) palette.onAccent else palette.inkMuted,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
      ) {
        Text(
          text = if (isCreatingAccount) "Already have an account? Sign In" else "New here? Create Account",
          fontSize = 13.5.sp,
          color = palette.inkMuted,
          modifier = Modifier
            .clickable(enabled = !isLoading) {
              onClearMessages()
              isCreatingAccount = !isCreatingAccount
            }
            .padding(vertical = 6.dp, horizontal = 8.dp),
        )
      }
      Spacer(Modifier.height(8.dp))
    }
  }
}
