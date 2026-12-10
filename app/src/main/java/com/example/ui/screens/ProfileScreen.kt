package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.model.AppSettings
import com.example.model.UserSession
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RuznegarCard
import com.example.ui.components.SoftButton
import com.example.ui.components.Surface2Box
import com.example.ui.theme.LocalRuznegarPalette
import com.example.ui.theme.parseHexColor
import com.example.util.AlarmHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    settings: AppSettings,
    session: UserSession?,
    onOpenAuthRegister: () -> Unit,
    onLogout: () -> Unit,
    onSaveSettings: (AppSettings) -> Unit,
    onBackupJson: () -> Unit,
    onRestoreJsonUri: (Uri) -> Unit,
    onShowToast: (String) -> Unit
) {
    val palette = LocalRuznegarPalette.current

    var userName by remember(settings) { mutableStateOf(settings.userName) }
    var userRole by remember(settings) { mutableStateOf(settings.userRole) }
    var pinEnabled by remember(settings) { mutableStateOf(settings.pinEnabled) }
    var pinCode by remember(settings) { mutableStateOf(settings.pinCode) }
    var theme by remember(settings) { mutableStateOf(settings.theme) }
    var primaryColor by remember(settings) { mutableStateOf(settings.primaryColor) }
    var font by remember(settings) { mutableStateOf(settings.font) }
    var fontSize by remember(settings) { mutableFloatStateOf(settings.fontSize.toFloat()) }
    var calendarType by remember(settings) { mutableStateOf(settings.calendarType) }
    var language by remember(settings) { mutableStateOf(settings.language) }
    var openRouterKey by remember(settings) { mutableStateOf(settings.openRouterKey) }
    var openRouterModel by remember(settings) { mutableStateOf(settings.openRouterModel) }
    var soundEnabled by remember(settings) { mutableStateOf(settings.soundEnabled) }

    var themeMenu by remember { mutableStateOf(false) }
    var fontMenu by remember { mutableStateOf(false) }
    var calMenu by remember { mutableStateOf(false) }
    var langMenu by remember { mutableStateOf(false) }
    var modelMenu by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onShowToast(if (granted) "مجوز اعلان سیستم فعال شد" else "مجوز اعلان رد شد")
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreJsonUri(uri)
    }

    val themeOptions = listOf(
        "light" to "روشن کلاسیک",
        "dark" to "تیره شب",
        "ocean" to "اقیانوسی روشن",
        "emerald" to "زمردی",
        "midnight" to "بنفش شبانه"
    )
    val fontOptions = listOf(
        "Vazirmatn" to "وزیرمتن (فارسی مدرن)",
        "Tahoma" to "تاهوما",
        "System" to "فونت سیستم"
    )
    val modelOptions = listOf(
        "openai/gpt-4o-mini" to "GPT-4o Mini",
        "google/gemini-2.0-flash-001" to "Gemini 2.0 Flash",
        "anthropic/claude-3.5-sonnet" to "Claude 3.5 Sonnet",
        "meta-llama/llama-3.3-70b-instruct" to "Llama 3.3 70B"
    )
    val colorSwatches = listOf("#2563eb", "#7c3aed", "#059669", "#dc2626", "#d97706", "#0891b2")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Account card
        item {
            RuznegarCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("حساب کاربری: ${settings.userName}", style = MaterialTheme.typography.titleSmall, color = palette.text)
                        Text(
                            text = "نام کاربری: ${session?.let { "@${it.username}" } ?: "مهمان (دمو)"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SoftButton("+ کاربر جدید", onClick = onOpenAuthRegister)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFEF2F2))
                                .clickable(onClick = onLogout)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("خروج از حساب", style = MaterialTheme.typography.labelMedium, color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Profile & PIN card
        item {
            RuznegarCard {
                Text("پروفایل و امنیت (احراز هویت PIN)", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it },
                    label = { Text("نام کاربر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = userRole,
                    onValueChange = { userRole = it },
                    label = { Text("نقش / عنوان") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(8.dp))
                Surface2Box(padding = 10.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("قفل امنیتی ۴ رقمی", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = palette.text)
                        Switch(checked = pinEnabled, onCheckedChange = { pinEnabled = it })
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { if (it.length <= 4) pinCode = it },
                    label = { Text("کد PIN (۴ رقم)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        // Personalization card
        item {
            RuznegarCard {
                Text("شخصی‌سازی رابط کاربری و تقویم", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Spacer(Modifier.height(10.dp))

                // Theme dropdown
                Box(modifier = Modifier.fillMaxWidth()) {
                    val themeLbl = themeOptions.find { it.first == theme }?.second ?: "روشن کلاسیک"
                    SoftButton(text = "تم برنامه: $themeLbl", onClick = { themeMenu = true }, modifier = Modifier.fillMaxWidth())
                    DropdownMenu(expanded = themeMenu, onDismissRequest = { themeMenu = false }) {
                        themeOptions.forEach { (k, lbl) ->
                            DropdownMenuItem(text = { Text(lbl) }, onClick = { theme = k; themeMenu = false })
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("رنگ اصلی", style = MaterialTheme.typography.labelMedium, color = palette.text)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorSwatches.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .border(
                                    width = if (primaryColor.equals(hex, ignoreCase = true)) 3.dp else 0.dp,
                                    color = palette.text,
                                    shape = CircleShape
                                )
                                .clickable { primaryColor = hex }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        val fLbl = fontOptions.find { it.first == font }?.second ?: font
                        SoftButton(text = "فونت: $fLbl", onClick = { fontMenu = true }, modifier = Modifier.fillMaxWidth())
                        DropdownMenu(expanded = fontMenu, onDismissRequest = { fontMenu = false }) {
                            fontOptions.forEach { (k, lbl) ->
                                DropdownMenuItem(text = { Text(lbl) }, onClick = { font = k; fontMenu = false })
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("اندازه فونت (${fontSize.toInt()}px)", style = MaterialTheme.typography.labelMedium, color = palette.text)
                Slider(
                    value = fontSize,
                    onValueChange = { fontSize = it },
                    valueRange = 12f..18f,
                    steps = 5
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        val calLbl = if (calendarType == "gregorian") "میلادی" else "شمسی (جلالی)"
                        SoftButton(text = "تقویم: $calLbl", onClick = { calMenu = true }, modifier = Modifier.fillMaxWidth())
                        DropdownMenu(expanded = calMenu, onDismissRequest = { calMenu = false }) {
                            DropdownMenuItem(text = { Text("شمسی (جلالی)") }, onClick = { calendarType = "shamsi"; calMenu = false })
                            DropdownMenuItem(text = { Text("میلادی") }, onClick = { calendarType = "gregorian"; calMenu = false })
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        val langLbl = if (language == "en") "English (LTR)" else "فارسی (RTL)"
                        SoftButton(text = "زبان: $langLbl", onClick = { langMenu = true }, modifier = Modifier.fillMaxWidth())
                        DropdownMenu(expanded = langMenu, onDismissRequest = { langMenu = false }) {
                            DropdownMenuItem(text = { Text("فارسی (RTL)") }, onClick = { language = "fa"; langMenu = false })
                            DropdownMenuItem(text = { Text("English (LTR)") }, onClick = { language = "en"; langMenu = false })
                        }
                    }
                }
            }
        }

        // OpenRouter & Notifications
        item {
            RuznegarCard {
                Text("اتصال هوش مصنوعی (OpenRouter) و اعلان‌ها", style = MaterialTheme.typography.titleSmall, color = palette.text)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = openRouterKey,
                    onValueChange = { openRouterKey = it },
                    label = { Text("کلید API سایت OpenRouter (اختیاری)") },
                    placeholder = { Text("sk-or-v1-...") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    val mLbl = modelOptions.find { it.first == openRouterModel }?.second ?: openRouterModel
                    SoftButton(text = "انتخاب مدل AI: $mLbl", onClick = { modelMenu = true }, modifier = Modifier.fillMaxWidth())
                    DropdownMenu(expanded = modelMenu, onDismissRequest = { modelMenu = false }) {
                        modelOptions.forEach { (k, lbl) ->
                            DropdownMenuItem(text = { Text(lbl) }, onClick = { openRouterModel = k; modelMenu = false })
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Surface2Box(padding = 10.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("اعلان و زنگ هشدار صوتی", style = MaterialTheme.typography.bodySmall, color = palette.text)
                        Switch(checked = soundEnabled, onCheckedChange = { soundEnabled = it })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftButton(
                        text = "مجوز اعلان سیستم",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onShowToast("اعلان‌های سیستم فعال است")
                            }
                        }
                    )
                    SoftButton(
                        text = "تست زنگ",
                        modifier = Modifier.weight(1f),
                        onClick = { AlarmHelper.playAlarmBeep() }
                    )
                }
            }
        }

        // Backup & Save bar
        item {
            RuznegarCard {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SoftButton("پشتیبان‌گیری (JSON)", onClick = onBackupJson)
                    SoftButton("بازیابی فایل", onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) })
                    PrimaryButton(
                        text = "ذخیره تمام تنظیمات",
                        modifier = Modifier.testTag("save_settings_button"),
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    userName = userName.trim().ifBlank { "کاربر" },
                                    userRole = userRole.trim(),
                                    pinEnabled = pinEnabled,
                                    pinCode = pinCode.trim().ifBlank { "1234" },
                                    theme = theme,
                                    primaryColor = primaryColor,
                                    font = font,
                                    fontSize = fontSize.toInt(),
                                    calendarType = calendarType,
                                    language = language,
                                    openRouterKey = openRouterKey.trim(),
                                    openRouterModel = openRouterModel,
                                    soundEnabled = soundEnabled
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}
