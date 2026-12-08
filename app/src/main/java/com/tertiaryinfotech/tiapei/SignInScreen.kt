package com.tertiaryinfotech.tiapei

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val EMAIL = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/** Sign-in with a 6-digit code sent to the user's email (the same as the web portal). */
@Composable
fun SignInScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    var codeSent by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val clean = email.trim().lowercase()

    fun sendCode(resend: Boolean = false) {
        if (busy || !EMAIL.matches(clean)) return
        scope.launch {
            busy = true; error = null; notice = null
            try {
                vm.sendCode(clean)
                email = clean; code = ""; codeSent = true
                if (resend) notice = "A new code is on its way."
            } catch (e: ApiException) { error = e.message }
            busy = false
        }
    }

    fun verify() {
        if (busy || code.length != 6) return
        scope.launch {
            busy = true; error = null; notice = null
            try { vm.verify(clean, code) } catch (e: ApiException) { error = e.message; code = "" }
            busy = false
        }
    }

    Column(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(NavyTop, NavyBottom))).systemBarsPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(56.dp))
        Text("TIA", color = Color.White, fontSize = 56.sp, fontWeight = FontWeight.ExtraBold)
        Text("L M S", color = Color.White.copy(alpha = 0.9f), fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
        Spacer(Modifier.height(6.dp))
        Text(Site.academy, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(P.surface).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(if (codeSent) "Enter your code" else "Sign in", color = P.ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(
                if (codeSent) "We sent a 6-digit code to $email. It is valid for 10 minutes."
                else "For students and teachers. Enter the email your academy account uses and we will send you a sign-in code.",
                color = P.muted, fontSize = 14.sp,
            )
            if (codeSent) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { raw ->
                        code = raw.filter(Char::isDigit).take(6)
                        if (code.length == 6) verify()
                    },
                    placeholder = { Text("6-digit code", Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                    textStyle = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, fontFamily = FontFamily.Monospace, letterSpacing = 4.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { verify() }),
                )
            } else {
                OutlinedTextField(
                    value = email, onValueChange = { email = it },
                    placeholder = { Text("Email address") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Go, autoCorrectEnabled = false),
                    keyboardActions = KeyboardActions(onGo = { sendCode() }),
                )
            }
            error?.let { Text(it, color = P.bad, fontSize = 13.sp) }
            if (error == null) notice?.let { Text(it, color = P.ok, fontSize = 13.sp) }

            PrimaryButton(
                if (codeSent) "Sign in" else "Email me a code",
                enabled = if (codeSent) code.length == 6 else EMAIL.matches(clean), busy = busy,
            ) { if (codeSent) verify() else sendCode() }

            if (codeSent) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { codeSent = false; code = ""; error = null; notice = null }) { Text("Use another email") }
                    TextButton(onClick = { sendCode(resend = true) }, enabled = !busy) { Text("Send again") }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        Text("Accounts are created by the academy when you enrol.", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp, textAlign = TextAlign.Center)
        TextButton(onClick = { context.openLink(Site.baseUrl) }) { Text("Find out about our courses", color = Color.White, fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(24.dp))
    }
}
