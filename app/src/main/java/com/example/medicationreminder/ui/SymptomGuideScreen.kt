package com.example.medicationreminder.ui

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.medicationreminder.domain.SymptomGuide
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SymptomGuideScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var attempt by remember { mutableIntStateOf(0) }
    val loaded by produceState<Result<SymptomGuide>?>(null, attempt) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.assets.open("symptom_reference.md").bufferedReader().use { SymptomGuide.parse(it.readText()) } }
        }
    }
    val guide = loaded?.getOrNull()
    if (guide == null) {
        Column(modifier.padding(24.dp)) {
            if (loaded == null) CircularProgressIndicator()
            else {
                Text("症状参考暂时无法加载", color = MaterialTheme.colorScheme.onBackground)
                TextButton(onClick = { attempt++ }) { Text("重试") }
            }
        }
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    var section by rememberSaveable { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val matches = remember(guide, query) { guide.entries.filter { it.matches(query) } }
    val combinations = remember(guide, query) { guide.combinations.filter { row ->
        query.trim().split(Regex("\\s+")).all { term -> row.any { it.contains(term, true) } }
    } }
    LaunchedEffect(query, section) { listState.scrollToItem(0) }
    Column(modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.tertiaryContainer) {
            Text("症状是线索，不是诊断。急症警报单独出现就可能需要立即就医，不必等多个症状凑齐。",
                Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("症状（56）", "症状组合", "就医与须知").forEachIndexed { index, title ->
                FilterChip(selected = section == index, onClick = { section = index }, label = { Text(title) })
            }
        }
        if (section != 2) {
            OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("搜索症状、原因或编号") }, singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null) },
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "清空搜索") } })
        }
        LazyColumn(state = listState, modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (section) {
                0 -> {
                    item { Text("找到 ${matches.size} 条 · 内容可离线查看", color = MaterialTheme.colorScheme.onBackground) }
                    if (matches.isEmpty()) item { GuideCard { Text("未找到匹配条目，请尝试其他关键词。没有匹配结果不代表没有健康问题。") } }
                    items(matches, key = { it.number }) { entry ->
                        GuideCard {
                            Text("${entry.number}. ${entry.title}", style = MaterialTheme.typography.titleLarge)
                            Text("可能原因与排查方向", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                            GuideText(entry.causes)
                            Text("就医时机与评估", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            GuideText(entry.advice)
                        }
                    }
                }
                1 -> {
                    item { Text("组合只提示排查方向，仍需医生评估。", color = MaterialTheme.colorScheme.onBackground) }
                    if (combinations.isEmpty()) item { GuideCard { Text("未找到匹配的症状组合，请尝试其他关键词。") } }
                    items(combinations) { row -> GuideCard {
                        Text(row[0], style = MaterialTheme.typography.titleMedium)
                        GuideText("排查方向：${row[1]}")
                        GuideText(row[2])
                    } }
                }
                else -> {
                    item { GuideCard { Text("阅读前请了解", style = MaterialTheme.typography.titleLarge); guide.introduction.forEach { GuideText(it) } } }
                    items(guide.levels) { row -> GuideCard { GuideText(row[0]); GuideText(row[1]) } }
                    item { GuideCard { Text("使用提醒", style = MaterialTheme.typography.titleLarge); guide.notes.forEach { GuideText(it) } } }
                    item { Text("资料：用户提供《身体56种异常症状与就医参考表（整合修订版）》。保留原文与来源链接；未作为自动诊断或个体用药建议。参考链接需联网打开。",
                        color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

@Composable
private fun GuideCard(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun GuideText(markdown: String) {
    val linkPattern = remember { Regex("\\[([^]]+)]\\((https://[^)]+)\\)") }
    val links = remember(markdown) { linkPattern.findAll(markdown).toList() }
    val body = remember(markdown) {
        val plain = linkPattern.replace(markdown, "")
        buildAnnotatedString {
            plain.split("**").forEachIndexed { index, part ->
                if (index % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) }
                else append(part)
            }
        }
    }
    Text(body, style = MaterialTheme.typography.bodyLarge)
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    links.forEach { link ->
        TextButton(onClick = {
            runCatching { uriHandler.openUri(link.groupValues[2]) }.onFailure {
                Toast.makeText(context, "无法打开参考链接，请检查浏览器和网络", Toast.LENGTH_SHORT).show()
            }
        }) { Text("参考来源：${link.groupValues[1]} ↗") }
    }
}
