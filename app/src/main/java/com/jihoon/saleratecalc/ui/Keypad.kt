package com.jihoon.saleratecalc.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jihoon.saleratecalc.R
import com.jihoon.saleratecalc.core.Currency
import com.jihoon.saleratecalc.core.KeypadExpression
import java.text.Collator
import java.util.Locale

// ───────────────────────── 공용 숫자 표시 상자 / 통화 버튼 / 알약 ─────────────────────────

/** 입력 값 표시 상자 (소프트 키보드 없음) — 탭하면 입력 대상이 되고 활성일 때 테두리가 강조된다. */
@Composable
fun ValueBox(
    text: String,
    placeholder: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    height: Dp = 62.dp,
    fontSize: TextUnit = 24.sp
) {
    val s = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val border = if (active) BorderStroke(2.dp, s.primary)
    else BorderStroke(1.dp, s.outline.copy(alpha = 0.35f))
    Surface(
        modifier = modifier.height(height).clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = s.surface,
        border = border
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (prefix.isNotEmpty()) {
                Text(
                    prefix,
                    fontSize = (fontSize.value * 0.72f).sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) s.primary else s.onSurfaceVariant,
                    maxLines = 1
                )
                Spacer(Modifier.width(4.dp))
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                if (text.isEmpty()) {
                    Text(
                        placeholder,
                        fontSize = 15.sp,
                        color = s.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                } else {
                    Text(
                        text,
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold,
                        color = s.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End
                    )
                }
            }
            if (suffix.isNotEmpty()) {
                Spacer(Modifier.width(3.dp))
                Text(
                    suffix,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (active) s.primary else s.onSurfaceVariant
                )
            }
        }
    }
}

/** 통화 선택 버튼 (깃발 + 현지 언어 통화 이름) */
@Composable
fun CurrencyPickerButton(
    currency: Currency,
    language: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 62.dp
) {
    val s = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Surface(
        modifier = modifier.height(height).clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = s.surface,
        border = BorderStroke(1.dp, s.outline.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (currency.flag.isNotBlank()) {
                Text(currency.flag, fontSize = 19.sp)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                currency.name(language),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = s.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
    }
}

/** 작은 알약 버튼 (빠른 할인 10/20/30/50%, +추가할인, 세금 없음/8%/10%) */
@Composable
fun CompactPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    val bg = if (selected) s.primaryContainer else s.surface
    val fg = if (selected) s.onPrimaryContainer else s.onSurfaceVariant
    val border = if (selected) BorderStroke(1.5.dp, s.primary)
    else BorderStroke(1.dp, s.outline.copy(alpha = 0.3f))
    Surface(
        modifier = modifier.height(40.dp).clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = bg,
        border = border
    ) {
        Box(Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
            Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1)
        }
    }
}

// ───────────────────────── 연산 기호 줄 (+ − × ÷ =) ─────────────────────────

@Composable
fun OperatorStrip(
    onOperator: (Char) -> Unit,
    onEquals: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OperatorKey("+", Modifier.weight(1f)) { onOperator(KeypadExpression.OP_PLUS) }
        OperatorKey("−", Modifier.weight(1f)) { onOperator(KeypadExpression.OP_MINUS) }
        OperatorKey("×", Modifier.weight(1f)) { onOperator(KeypadExpression.OP_TIMES) }
        OperatorKey("÷", Modifier.weight(1f)) { onOperator(KeypadExpression.OP_DIVIDE) }
        OperatorKey("=", Modifier.weight(1f), primary = true, onClick = onEquals)
    }
}

@Composable
private fun OperatorKey(
    label: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    val s = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier.height(46.dp).clip(shape).clickable(onClick = onClick),
        shape = shape,
        color = if (primary) s.primary else s.surface,
        border = if (primary) null else BorderStroke(1.dp, s.outline.copy(alpha = 0.3f))
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                label,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (primary) s.onPrimary else s.primary
            )
        }
    }
}

// ───────────────────────── 공용 4×4 내장 숫자 키패드 ─────────────────────────

@Composable
fun NumericKeypad4x4(
    modifier: Modifier = Modifier,
    dotEnabled: Boolean = true,
    operatorStripOpen: Boolean = false,
    row2Text: String = "⇅",
    row2Desc: String = "",
    row3Desc: String = "",
    onDigit: (Char) -> Unit,
    onDoubleZero: () -> Unit,
    onDot: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onRow2: () -> Unit,
    onRow3: () -> Unit
) {
    val s = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val keyColor = if (dark) s.surfaceVariant else s.surface
    val keyBorder = BorderStroke(
        1.dp,
        if (dark) s.outline.copy(alpha = 0.5f) else s.outline.copy(alpha = 0.22f)
    )
    val digitStyle = MaterialTheme.typography.headlineMedium.copy(
        fontSize = 28.sp,
        fontWeight = FontWeight.SemiBold
    )
    val backspaceDesc = stringResource(R.string.keypad_backspace)
    val clearDesc = stringResource(R.string.keypad_clear)
    val gap = 8.dp

    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        // 1행: 7 8 9 ⌫
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            DigitKey("7", digitStyle, Modifier.weight(1f), keyColor, keyBorder) { onDigit('7') }
            DigitKey("8", digitStyle, Modifier.weight(1f), keyColor, keyBorder) { onDigit('8') }
            DigitKey("9", digitStyle, Modifier.weight(1f), keyColor, keyBorder) { onDigit('9') }
            KeypadKey(
                modifier = Modifier.weight(1f),
                container = keyColor,
                border = keyBorder,
                desc = backspaceDesc,
                onClick = onBackspace
            ) {
                BackspaceGlyph(color = s.primary, tint = keyColor)
            }
        }
        // 2행: 4 5 6 ⇅ (환율) / ⇄ (계산)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            DigitKey("4", digitStyle, Modifier.weight(1f), keyColor, keyBorder) { onDigit('4') }
            DigitKey("5", digitStyle, Modifier.weight(1f), keyColor, keyBorder) { onDigit('5') }
            DigitKey("6", digitStyle, Modifier.weight(1f), keyColor, keyBorder) { onDigit('6') }
            KeypadKey(
                modifier = Modifier.weight(1f),
                container = keyColor,
                border = keyBorder,
                desc = row2Desc,
                onClick = onRow2
            ) {
                Text(row2Text, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = s.primary)
            }
        }
        // 3행: 1 2 3 +−×=
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            DigitKey("1", digitStyle, Modifier.weight(1f), keyColor, keyBorder) { onDigit('1') }
            DigitKey("2", digitStyle, Modifier.weight(1f), keyColor, keyBorder) { onDigit('2') }
            DigitKey("3", digitStyle, Modifier.weight(1f), keyColor, keyBorder) { onDigit('3') }
            KeypadKey(
                modifier = Modifier.weight(1f),
                container = if (operatorStripOpen) s.primaryContainer else keyColor,
                border = if (operatorStripOpen) BorderStroke(1.5.dp, s.primary) else keyBorder,
                desc = row3Desc,
                onClick = onRow3
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("+−", fontSize = 15.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = s.primary)
                    Text("×=", fontSize = 15.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, color = s.primary)
                }
            }
        }
        // 4행: 0 00 . C
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            DigitKey("0", digitStyle, Modifier.weight(1f), keyColor, keyBorder) { onDigit('0') }
            KeypadKey(
                modifier = Modifier.weight(1f),
                container = keyColor,
                border = keyBorder,
                onClick = onDoubleZero
            ) {
                Text("00", style = digitStyle, color = s.onSurface)
            }
            KeypadKey(
                modifier = Modifier.weight(1f),
                container = keyColor,
                border = keyBorder,
                enabled = dotEnabled,
                onClick = onDot
            ) {
                Text(
                    ".",
                    style = digitStyle,
                    color = if (dotEnabled) s.onSurface else s.onSurfaceVariant.copy(alpha = 0.35f)
                )
            }
            KeypadKey(
                modifier = Modifier.weight(1f),
                container = keyColor,
                border = keyBorder,
                desc = clearDesc,
                onClick = onClear
            ) {
                Text("C", style = digitStyle, color = s.primary)
            }
        }
    }
}

@Composable
private fun KeypadKey(
    modifier: Modifier = Modifier,
    container: Color,
    border: BorderStroke,
    onClick: () -> Unit,
    enabled: Boolean = true,
    desc: String? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val base = modifier.height(62.dp).clip(shape)
    val modifierWithDesc = if (desc.isNullOrBlank()) base else base.semantics { contentDescription = desc }
    Surface(
        modifier = modifierWithDesc.clickable(enabled = enabled, onClick = onClick),
        shape = shape,
        color = if (enabled) container else container.copy(alpha = 0.55f),
        border = border,
        shadowElevation = 0.dp
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
private fun DigitKey(
    text: String,
    style: TextStyle,
    modifier: Modifier,
    container: Color,
    border: BorderStroke,
    onClick: () -> Unit
) {
    KeypadKey(modifier = modifier, container = container, border = border, onClick = onClick) {
        Text(text, style = style, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** 참고 스크린샷의 파란 지우기(⌫) 아이콘 */
@Composable
private fun BackspaceGlyph(color: Color, tint: Color) {
    Canvas(Modifier.size(width = 34.dp, height = 26.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.36f, 0f)
            lineTo(w, 0f)
            lineTo(w, h)
            lineTo(w * 0.36f, h)
            lineTo(0f, h / 2f)
            close()
        }
        drawPath(path, color)
        val cx = w * 0.67f
        val cy = h / 2f
        val d = h * 0.2f
        val stroke = h * 0.13f
        drawLine(tint, Offset(cx - d, cy - d), Offset(cx + d, cy + d), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(tint, Offset(cx - d, cy + d), Offset(cx + d, cy - d), strokeWidth = stroke, cap = StrokeCap.Round)
    }
}

// ───────────────────────── 전체 통화 검색 선택 창 ─────────────────────────

/**
 * 전체 통화(ISO 4217 166개) 검색 선택 창.
 * - 검색어로 이름(KO/JA/EN)·코드·기호를 즉시 걸러낸다.
 * - 즐겨찾기(고정 통화)는 맨 위에 모아 보여 주고, 나머지는 이름순으로 정렬한다.
 * - ‘목록 편집’을 누르면 체크박스 모드가 되어 즐겨찾기를 고정/해제한다.
 */
@Composable
fun CurrencyPickerDialog(
    title: String,
    currencies: List<Currency>,
    favoriteCodes: List<String>,
    selectedCode: String,
    language: String,
    onSelect: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var editMode by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }

    val locale = remember(language) {
        Locale.forLanguageTag(
            when (language) {
                "ja" -> "ja-JP"
                "en" -> "en-US"
                else -> "ko-KR"
            }
        )
    }
    val collator = remember(locale) { Collator.getInstance(locale) }
    val favSet = remember(favoriteCodes) { favoriteCodes.toSet() }

    val filtered = remember(currencies, query) {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            currencies
        } else {
            currencies.filter { c ->
                c.code.lowercase(Locale.ROOT).contains(q) ||
                    c.nameKo.lowercase(Locale.ROOT).contains(q) ||
                    c.nameJa.lowercase(Locale.ROOT).contains(q) ||
                    c.nameEn.lowercase(Locale.ROOT).contains(q) ||
                    c.symbol.lowercase(Locale.ROOT).contains(q)
            }
        }
    }
    val sortedAll = remember(filtered, language) {
        filtered.sortedWith { a, b -> collator.compare(a.name(language), b.name(language)) }
    }
    val favorites = remember(filtered, favoriteCodes) {
        favoriteCodes.mapNotNull { code -> filtered.firstOrNull { it.code == code } }
    }
    val rest = remember(sortedAll, favSet) { sortedAll.filter { it.code !in favSet } }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val s = MaterialTheme.colorScheme
        Surface(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.9f).padding(horizontal = 10.dp),
            shape = RoundedCornerShape(20.dp),
            color = s.background,
            tonalElevation = 3.dp
        ) {
            Column(Modifier.fillMaxSize()) {
                // 머리글: From Currency / To Currency / Currency + ?
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(s.surfaceVariant)
                        .padding(start = 18.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        color = s.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    IconButton(onClick = { showHelp = !showHelp }) {
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (showHelp) s.primary else s.onSurfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "?",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (showHelp) s.onPrimary else s.surface
                            )
                        }
                    }
                }
                // 검색창
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(40) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    placeholder = { Text(stringResource(R.string.currency_search_hint), fontSize = 17.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    trailingIcon = if (query.isNotEmpty()) {
                        {
                            IconButton(onClick = { query = "" }) {
                                Text("✕", fontSize = 18.sp, color = s.onSurfaceVariant)
                            }
                        }
                    } else null
                )
                if (showHelp) {
                    Text(
                        stringResource(R.string.currency_help),
                        modifier = Modifier.padding(horizontal = 18.dp).padding(bottom = 8.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = s.onSurfaceVariant
                    )
                }
                if (editMode) {
                    Text(
                        stringResource(R.string.currency_edit_hint),
                        modifier = Modifier.padding(horizontal = 18.dp).padding(bottom = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = s.primary
                    )
                }
                // 통화 목록
                val listTitle = stringResource(R.string.currency_section_all)
                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (editMode) {
                        items(sortedAll, key = { "edit-" + it.code }) { c ->
                            CurrencyRow(
                                currency = c,
                                language = language,
                                selected = c.code == selectedCode,
                                favorite = c.code in favSet,
                                editMode = true,
                                onClick = { onToggleFavorite(c.code) },
                                onToggleFavorite = { onToggleFavorite(c.code) }
                            )
                        }
                    } else {
                        if (query.isBlank() && favorites.isNotEmpty()) {
                            item(key = "hdr-fav") {
                                PickerSectionHeader(stringResource(R.string.currency_section_favorites))
                            }
                            items(favorites, key = { "fav-" + it.code }) { c ->
                                CurrencyRow(
                                    currency = c,
                                    language = language,
                                    selected = c.code == selectedCode,
                                    favorite = true,
                                    editMode = false,
                                    onClick = { onSelect(c.code) },
                                    onToggleFavorite = { onToggleFavorite(c.code) }
                                )
                            }
                        }
                        if (query.isBlank() && rest.isNotEmpty()) {
                            item(key = "hdr-all") { PickerSectionHeader(listTitle) }
                        }
                        items(rest, key = { "all-" + it.code }) { c ->
                            CurrencyRow(
                                currency = c,
                                language = language,
                                selected = c.code == selectedCode,
                                favorite = false,
                                editMode = false,
                                onClick = { onSelect(c.code) },
                                onToggleFavorite = { onToggleFavorite(c.code) }
                            )
                        }
                        if (filtered.isEmpty()) {
                            item(key = "empty") {
                                Text(
                                    stringResource(R.string.currency_search_empty),
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    textAlign = TextAlign.Center,
                                    color = s.onSurfaceVariant,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }
                // 아래 두 버튼: 목록 편집(완료) | 취소
                HorizontalDivider(color = s.outline.copy(alpha = 0.2f))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { editMode = !editMode },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            stringResource(if (editMode) R.string.currency_edit_done else R.string.currency_edit_list),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            stringResource(R.string.currency_cancel),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerSectionHeader(text: String) {
    val s = MaterialTheme.colorScheme
    Text(
        text,
        modifier = Modifier
            .fillMaxWidth()
            .background(s.surfaceVariant.copy(alpha = 0.7f))
            .padding(horizontal = 18.dp, vertical = 6.dp),
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = s.primary
    )
}

@Composable
private fun CurrencyRow(
    currency: Currency,
    language: String,
    selected: Boolean,
    favorite: Boolean,
    editMode: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val s = MaterialTheme.colorScheme
    val rowBg = if (!editMode && selected) s.primaryContainer.copy(alpha = 0.55f) else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (currency.flag.isNotBlank()) {
            Text(currency.flag, fontSize = 22.sp)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                currency.name(language),
                fontSize = 17.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = s.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(currency.code, fontSize = 13.sp, color = s.onSurfaceVariant)
        }
        if (editMode) {
            Checkbox(checked = favorite, onCheckedChange = { onToggleFavorite() })
        } else {
            RadioButton(selected = selected, onClick = onClick)
        }
    }
    HorizontalDivider(thickness = 0.5.dp, color = s.outline.copy(alpha = 0.18f))
}
