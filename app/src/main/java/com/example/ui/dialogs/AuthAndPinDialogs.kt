package com.example.ui.dialogs

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SoftButton
import com.example.ui.theme.LocalRuznegarPalette

@Composable
fun AuthDialog(
    initialTab: String,
    authError: String?,
    canDismiss: Boolean,
    onDismiss: () -> Unit,
    onLogin: (String, String) -> Unit,
    onDemoLogin: () -> Unit,
    onRegister: (String, String, String, String, String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    var tab by remember(initialTab) { mutableStateOf(initialTab) }

    var loginUser by remember { mutableStateOf("") }
    var loginPass by remember { mutableStateOf("") }

    var regName by remember { mutableStateOf("") }
    var regUsername by remember { mutableStateOf("") }
    var regRole by remember { mutableStateOf("") }
    var regPass by remember { mutableStateOf("") }
    var regPass2 by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss,
            usePlatformDefaultWidth = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("auth_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ruznegar_logo),
                    contentDescription = "لوگوی روزنگار",
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
                Text(
                    text = "خوش آمدید به روزنگار",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Text(
                    text = "برنامه‌ریزی شخصی و حرفه‌ای با حساب اختصاصی",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface2)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoftButton(
                        text = "ورود",
                        selected = tab == "login",
                        onClick = { tab = "login" },
                        modifier = Modifier.weight(1f).testTag("auth_tab_login")
                    )
                    SoftButton(
                        text = "ثبت‌نام کاربر جدید",
                        selected = tab == "register",
                        onClick = { tab = "register" },
                        modifier = Modifier.weight(1f).testTag("auth_tab_register")
                    )
                }

                if (tab == "login") {
                    OutlinedTextField(
                        value = loginUser,
                        onValueChange = { loginUser = it },
                        label = { Text("نام کاربری") },
                        placeholder = { Text("مثلاً: ebrahim") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("login_username_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = loginPass,
                        onValueChange = { loginPass = it },
                        label = { Text("رمز عبور") },
                        placeholder = { Text("••••••") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    if (!authError.isNullOrBlank()) {
                        Text(
                            text = authError,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFEF4444),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    PrimaryButton(
                        text = "ورود به حساب",
                        onClick = { onLogin(loginUser, loginPass) },
                        modifier = Modifier.fillMaxWidth().testTag("login_submit_button")
                    )
                    SoftButton(
                        text = "ورود سریع با حساب دمو",
                        onClick = onDemoLogin,
                        modifier = Modifier.fillMaxWidth().testTag("demo_login_button")
                    )
                } else {
                    OutlinedTextField(
                        value = regName,
                        onValueChange = { regName = it },
                        label = { Text("نام و نام خانوادگی *") },
                        placeholder = { Text("مثلاً: علی محمدی") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("reg_name_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = regUsername,
                            onValueChange = { regUsername = it },
                            label = { Text("نام کاربری (انگلیسی) *") },
                            placeholder = { Text("ali_m") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("reg_username_input"),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    OutlinedTextField(
                        value = regRole,
                        onValueChange = { regRole = it },
                        label = { Text("عنوان / نقش شغلی") },
                        placeholder = { Text("مثلاً: مدیر پروژه") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = regPass,
                            onValueChange = { regPass = it },
                            label = { Text("رمز عبور *") },
                            placeholder = { Text("حداقل ۴ کاراکتر") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = regPass2,
                            onValueChange = { regPass2 = it },
                            label = { Text("تکرار رمز *") },
                            placeholder = { Text("••••") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                    if (!authError.isNullOrBlank()) {
                        Text(
                            text = authError,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFEF4444),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    PrimaryButton(
                        text = "ایجاد حساب و ورود",
                        onClick = { onRegister(regName, regUsername, regRole, regPass, regPass2) },
                        modifier = Modifier.fillMaxWidth().testTag("reg_submit_button")
                    )
                }

                Text(
                    text = "طراحی و توسعه: ابراهیم غلامزاده جفره • Ebrahim Gholamzadeh Jofreh",
                    fontSize = 10.sp,
                    color = palette.muted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun PinOverlayDialog(
    pinError: Boolean,
    onUnlock: (String) -> Unit
) {
    val palette = LocalRuznegarPalette.current
    var inputPin by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .testTag("pin_overlay_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = palette.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "قفل امنیتی",
                        tint = Color.White
                    )
                }
                Text("ورود امن به روزنگار", style = MaterialTheme.typography.titleMedium, color = palette.text)
                Text("رمز ۴ رقمی خود را وارد کنید", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                OutlinedTextField(
                    value = inputPin,
                    onValueChange = { if (it.length <= 4) inputPin = it },
                    placeholder = { Text("••••") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("pin_unlock_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                if (pinError) {
                    Text("رمز اشتباه است", style = MaterialTheme.typography.bodySmall, color = Color(0xFFEF4444))
                }
                PrimaryButton(
                    text = "باز کردن برنامه",
                    onClick = { onUnlock(inputPin) },
                    modifier = Modifier.fillMaxWidth().testTag("pin_unlock_button")
                )
            }
        }
    }
}
