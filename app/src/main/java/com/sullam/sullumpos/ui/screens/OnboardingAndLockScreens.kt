package com.sullam.sullumpos.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sullam.sullumpos.R
import com.sullam.sullumpos.core.MoneyUtils
import com.sullam.sullumpos.core.SecurityUtils
import com.sullam.sullumpos.domain.BusinessType
import com.sullam.sullumpos.ui.components.AccentGoldButton
import com.sullam.sullumpos.ui.components.OutlineGreenButton
import com.sullam.sullumpos.ui.components.PinPad
import com.sullam.sullumpos.ui.components.PrimaryGreenButton
import com.sullam.sullumpos.ui.components.SegmentedToggle
import com.sullam.sullumpos.ui.components.SullamCard
import com.sullam.sullumpos.ui.theme.SullamThemeTokens
import kotlinx.coroutines.delay

/** S01 — Splash Screen */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val c = SullamThemeTokens.colors
    LaunchedEffect(Unit) {
        delay(900)
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.greenHero),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.sullam_icon_clean),
                contentDescription = "شعار سُلّم",
                modifier = Modifier
                    .size(110.dp)
                    .clip(RoundedCornerShape(28.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "سُلَّم",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                color = c.gold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "حساباتك واضحة، ومكسبك طالع",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.92f)
            )
        }
    }
}

private data class OnboardingSlide(val icon: ImageVector, val title: String, val subtitle: String)

/** S02 — 3 Onboarding Slides */
@Composable
fun OnboardingWelcomeScreen(onContinue: () -> Unit) {
    val c = SullamThemeTokens.colors
    val slides = remember {
        listOf(
            OnboardingSlide(Icons.Rounded.QrCodeScanner, "بيع بسرعة", "امسح الباركود وخلّص الفاتورة في ثواني ومن غير إنترنت."),
            OnboardingSlide(Icons.Rounded.People, "اعرف مين عليه ومين له", "صفحة واضحة لكل عميل ومورد بكشف حساب كامل ودفعات."),
            OnboardingSlide(Icons.Rounded.Assessment, "اعرف مكسبك الحقيقي", "أرباح اليوم والشهر والسنة وتقارير PDF جاهزة للواتساب.")
        )
    }
    var page by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(
                onClick = onContinue,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_skip")
            ) {
                Text("تخطي", color = c.inkSecondary, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.weight(1f))
        AnimatedContent(targetState = page, label = "slide") { idx ->
            val slide = slides[idx]
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(CircleShape)
                        .background(c.greenSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(slide.icon, contentDescription = null, tint = c.greenText, modifier = Modifier.size(64.dp))
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = c.ink,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = slide.subtitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = c.inkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
        Spacer(Modifier.weight(1f))
        // Dots indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            slides.indices.forEach { i ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(10.dp)
                        .width(if (i == page) 28.dp else 10.dp)
                        .clip(CircleShape)
                        .background(if (i == page) c.greenHero else c.borderStrong)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        if (page < slides.lastIndex) {
            PrimaryGreenButton(
                text = "التالي",
                onClick = { page++ },
                modifier = Modifier.fillMaxWidth(),
                testTag = "onboarding_next"
            )
        } else {
            AccentGoldButton(
                text = "يلا نبدأ",
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth(),
                testTag = "onboarding_start"
            )
        }
    }
}

/** S03 & S04 — Shop Setup + Optional PIN Setup */
@Composable
fun ShopSetupFlowScreen(
    onComplete: (
        shopName: String,
        phone: String,
        businessType: String,
        currency: String,
        currencyFullName: String,
        useArabicIndic: Boolean,
        loadStarterItems: Boolean,
        pin: String?
    ) -> Unit
) {
    val c = SullamThemeTokens.colors
    var step by remember { mutableIntStateOf(0) } // 0=shop details, 1=create pin, 2=show recovery code
    var shopName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(BusinessType.SUPERMARKET) }
    var selectedCurrencyIdx by remember { mutableIntStateOf(0) }
    var useArabicIndic by remember { mutableStateOf(true) }
    var loadStarterItems by remember { mutableStateOf(false) } // Default EMPTY as confirmed by user!
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val currencies = listOf(
        "ج" to "جنيه مصري",
        "ر.س" to "ريال سعودي",
        "د.إ" to "درهم إماراتي",
        "د.ك" to "دينار كويتي",
        "د.أ" to "دينار أردني"
    )

    var pinDraft by remember { mutableStateOf("") }
    var pinConfirm by remember { mutableStateOf("") }
    var isConfirmingPin by remember { mutableStateOf(false) }
    var pinError by remember { mutableStateOf<String?>(null) }
    val recoveryCode = remember { SecurityUtils.generateRecoveryCode() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when (step) {
            0 -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = c.greenHero, modifier = Modifier.size(32.dp))
                    Text("إعداد المحل", style = MaterialTheme.typography.headlineLarge, color = c.ink)
                }
                Text("خطوة واحدة سريعة علشان نجهزلك التطبيق.", style = MaterialTheme.typography.bodyLarge, color = c.inkSecondary)

                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it; errorMsg = null },
                    label = { Text("اسم المحل (إجباري)") },
                    placeholder = { Text("مثال: محل الحاج محمود") },
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth().testTag("setup_shop_name"),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم تليفون المحل (اختياري)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("setup_shop_phone"),
                    shape = RoundedCornerShape(14.dp)
                )

                Text("نوع النشاط", style = MaterialTheme.typography.titleMedium, color = c.ink)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BusinessType.entries.chunked(2).forEach { rowTypes ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowTypes.forEach { bt ->
                                val selected = selectedType == bt
                                Surface(
                                    modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) c.greenHero else c.card,
                                    border = BorderStroke(1.dp, if (selected) c.greenHero else c.cardBorder),
                                    onClick = { selectedType = bt }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            bt.label,
                                            color = if (selected) Color.White else c.ink,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (rowTypes.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                Text("العملة", style = MaterialTheme.typography.titleMedium, color = c.ink)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    currencies.chunked(3).forEach { chunk ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            chunk.forEach { (sym, full) ->
                                val idx = currencies.indexOf(sym to full)
                                val sel = idx == selectedCurrencyIdx
                                Surface(
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (sel) c.greenSoft else c.card,
                                    border = BorderStroke(1.dp, if (sel) c.greenHero else c.cardBorder),
                                    onClick = { selectedCurrencyIdx = idx }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                        Text(
                                            full.split(" ").first() + " ($sym)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (sel) c.greenText else c.ink,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text("شكل الأرقام", style = MaterialTheme.typography.titleMedium, color = c.ink)
                SegmentedToggle(
                    options = listOf("عربية (١٢٣)", "إنجليزية (123)"),
                    selectedIndex = if (useArabicIndic) 0 else 1,
                    onSelected = { useArabicIndic = it == 0 }
                )

                SullamCard(onClick = { loadStarterItems = !loadStarterItems }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = loadStarterItems, onCheckedChange = { loadStarterItems = it })
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تحميل أصناف مبدئية للتجربة (اختياري)", style = MaterialTheme.typography.titleSmall, color = c.ink)
                            Text("لو تركته غير محدد هيبدأ المحل فاضي تمامًا.", style = MaterialTheme.typography.bodyMedium, color = c.inkSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                PrimaryGreenButton(
                    text = "كمّل",
                    onClick = {
                        if (shopName.trim().length < 2) {
                            errorMsg = "اكتب اسم المحل (حرفين على الأقل)"
                        } else {
                            step = 1
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "setup_continue_btn"
                )
            }

            1 -> {
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.size(68.dp).clip(CircleShape).background(c.greenSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = c.greenText, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        if (!isConfirmingPin) "اعمل رقم سرّي (PIN)" else "أكّد الرقم السري",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.ink
                    )
                    Text(
                        "علشان محدش غيرك يشوف حساباتك",
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.inkSecondary
                    )
                    Spacer(Modifier.height(24.dp))
                    PinPad(
                        enteredLength = if (!isConfirmingPin) pinDraft.length else pinConfirm.length,
                        useArabicIndic = useArabicIndic,
                        errorMessage = pinError,
                        onDigit = { d ->
                            pinError = null
                            if (!isConfirmingPin) {
                                if (pinDraft.length < 4) pinDraft += d
                                if (pinDraft.length == 4) isConfirmingPin = true
                            } else {
                                if (pinConfirm.length < 4) pinConfirm += d
                                if (pinConfirm.length == 4) {
                                    if (pinConfirm == pinDraft) {
                                        step = 2
                                    } else {
                                        pinError = "الرقمين مش متطابقين. جرب تاني."
                                        pinDraft = ""
                                        pinConfirm = ""
                                        isConfirmingPin = false
                                    }
                                }
                            }
                        },
                        onDelete = {
                            if (!isConfirmingPin) {
                                if (pinDraft.isNotEmpty()) pinDraft = pinDraft.dropLast(1)
                            } else {
                                if (pinConfirm.isNotEmpty()) pinConfirm = pinConfirm.dropLast(1)
                            }
                        }
                    )
                    Spacer(Modifier.height(24.dp))
                    OutlineGreenButton(
                        text = "مش دلوقتي (تخطي القفل)",
                        onClick = {
                            val (sym, full) = currencies[selectedCurrencyIdx]
                            onComplete(shopName, phone, selectedType.name, sym, full, useArabicIndic, loadStarterItems, null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "skip_pin_btn"
                    )
                }
            }

            2 -> {
                Spacer(Modifier.height(24.dp))
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = c.greenText, modifier = Modifier.size(72.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("اتفعّل القفل بنجاح!", style = MaterialTheme.typography.headlineMedium, color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "احفظ رمز الاسترجاع ده في مكان آمن لو نسيت الرقم السري:",
                        style = MaterialTheme.typography.bodyLarge,
                        color = c.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    SullamCard(containerColor = c.goldSoft, borderColor = c.gold) {
                        Text(
                            text = MoneyUtils.formatDigits(recoveryCode, useArabicIndic),
                            style = MaterialTheme.typography.displayMedium,
                            color = c.goldText,
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(28.dp))
                    PrimaryGreenButton(
                        text = "تمام — ابدأ استخدام سُلّم",
                        onClick = {
                            val (sym, full) = currencies[selectedCurrencyIdx]
                            onComplete(shopName, phone, selectedType.name, sym, full, useArabicIndic, loadStarterItems, pinDraft)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "finish_setup_btn"
                    )
                }
            }
        }
    }
}

/** S05 — App Lock Screen */
@Composable
fun LockScreen(
    shopName: String,
    useArabicIndic: Boolean,
    onVerifyPin: (String) -> Boolean,
    onVerifyRecovery: (String) -> Boolean
) {
    val c = SullamThemeTokens.colors
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var failedCount by remember { mutableIntStateOf(0) }
    var lockoutSeconds by remember { mutableIntStateOf(0) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var recoveryInput by remember { mutableStateOf("") }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000)
            lockoutSeconds--
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.sullam_icon_clean),
                contentDescription = "شعار سُلّم",
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(18.dp))
            )
            Spacer(Modifier.height(14.dp))
            Text(shopName.ifBlank { "سُلَّم" }, style = MaterialTheme.typography.headlineMedium, color = c.ink)
            Text(
                if (lockoutSeconds > 0) "استنى ${MoneyUtils.formatDigits(lockoutSeconds.toString(), useArabicIndic)} ثانية وحاول تاني"
                else "ادخل الرقم السري للفتح",
                style = MaterialTheme.typography.bodyLarge,
                color = if (lockoutSeconds > 0) c.debtRed else c.inkSecondary
            )
            Spacer(Modifier.height(24.dp))
            PinPad(
                enteredLength = entered.length,
                useArabicIndic = useArabicIndic,
                errorMessage = errorMsg,
                onDigit = { d ->
                    if (lockoutSeconds > 0) return@PinPad
                    errorMsg = null
                    if (entered.length < 4) entered += d
                    if (entered.length == 4) {
                        if (onVerifyPin(entered)) {
                            entered = ""
                            failedCount = 0
                        } else {
                            failedCount++
                            entered = ""
                            errorMsg = "الرمز غلط. جرب تاني."
                            if (failedCount >= 5) {
                                lockoutSeconds = 30
                                failedCount = 0
                            }
                        }
                    }
                },
                onDelete = { if (entered.isNotEmpty()) entered = entered.dropLast(1) }
            )
            Spacer(Modifier.height(20.dp))
            TextButton(onClick = { showRecoveryDialog = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("نسيت الرمز؟", color = c.greenText, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showRecoveryDialog) {
        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            containerColor = c.card,
            title = { Text("استرجاع القفل", color = c.ink) },
            text = {
                OutlinedTextField(
                    value = recoveryInput,
                    onValueChange = { recoveryInput = it },
                    label = { Text("رمز الاسترجاع (٨ أرقام)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (onVerifyRecovery(recoveryInput)) showRecoveryDialog = false
                    else errorMsg = "رمز الاسترجاع غير صحيح"
                }) { Text("دخول", color = c.greenText, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showRecoveryDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
