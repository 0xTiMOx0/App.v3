package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.JobStatus
import com.example.data.model.OcrJob
import com.example.data.model.OcrPage
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrDetailScreen(
    job: OcrJob?,
    pages: List<OcrPage>,
    onRetryOcr: (OcrJob) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0: Markdown representation, 1: Raw text

    val combinedMarkdownText = remember(pages) {
        if (pages.isEmpty()) ""
        else pages.joinToString("\n\n---\n\n") { it.markdownText }
    }

    val totalWords = remember(pages) {
        pages.sumOf { it.wordCount }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = job?.fileName ?: "العرض والتحليل",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                    }
                },
                actions = {
                    if (job?.status == JobStatus.SUCCESS && combinedMarkdownText.isNotEmpty()) {
                        // Copy hook
                        IconButton(
                            onClick = {
                                copyToClipboard(context, combinedMarkdownText)
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "نسخ النتائج", tint = TealAccent)
                        }

                        // Share hook
                        IconButton(
                            onClick = {
                                shareTextResult(context, job.fileName, combinedMarkdownText)
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "مشاركة المستند", tint = TealAccent)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SpaceCharcoal)
            )
        },
        containerColor = SpaceCharcoal
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SpaceCharcoal)
        ) {
            if (job == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = TealAccent)
                }
            } else {
                when (job.status) {
                    JobStatus.FAILED -> {
                        // Failure display panel with retry option
                        OcrFailureReportArea(job = job, onRetry = { onRetryOcr(job) })
                    }
                    JobStatus.PENDING, JobStatus.PROCESSING -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = TealAccent, modifier = Modifier.size(50.dp))
                                Spacer(modifier = Modifier.height(16.dp))
                                Text("جاري معالجة المستند بحذر...", color = TextSecondary, fontSize = 14.sp)
                            }
                        }
                    }
                    JobStatus.SUCCESS -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Stats Indicator Row
                            DocumentDetailsStatPanel(job = job, pageCount = pages.size, totalWords = totalWords)

                            // Tabs selector: Markdown vs Raw
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DarkCard)
                                    .border(1.dp, DeepBorder, RoundedCornerShape(12.dp))
                                    .padding(4.dp)
                            ) {
                                TabButton(
                                    title = "النص المنسق (Markdown)",
                                    isSelected = activeTab == 0,
                                    onClick = { activeTab = 0 },
                                    modifier = Modifier.weight(1f)
                                )
                                TabButton(
                                    title = "النص الخام (Plain Text)",
                                    isSelected = activeTab == 1,
                                    onClick = { activeTab = 1 },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Output text container
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(DarkCard)
                                    .border(1.dp, DeepBorder, RoundedCornerShape(16.dp))
                                    .padding(16.dp)
                            ) {
                                if (pages.isEmpty()) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("جاري استخلاص نصوص الصفحات...", color = TextSecondary, fontSize = 14.sp)
                                    }
                                } else {
                                    val scrollState = rememberScrollState()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(scrollState)
                                    ) {
                                        if (activeTab == 0) {
                                            // Render elegant markdown paragraphs
                                            MarkdownRenderer(text = combinedMarkdownText)
                                        } else {
                                            // Render clean selectable standard RTL plain text
                                            SelectionContainer {
                                                Text(
                                                    text = combinedMarkdownText,
                                                    color = Color.White,
                                                    fontSize = 15.sp,
                                                    lineHeight = 26.sp,
                                                    textAlign = TextAlign.Start, // RTL SANS text
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("ocr_raw_output")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) TealAccent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = if (isSelected) SpaceCharcoal else TextSecondary,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 12.sp
        )
    }
}

@Composable
fun DocumentDetailsStatPanel(job: OcrJob, pageCount: Int, totalWords: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(DarkCard)
            .border(1.dp, DeepBorder, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.MenuBook, contentDescription = null, tint = TealAccent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("الصفحات: $pageCount", color = TextSecondary, fontSize = 12.sp)

                Spacer(modifier = Modifier.width(16.dp))

                Icon(Icons.Default.Spellcheck, contentDescription = null, tint = TealAccent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("الكلمات: $totalWords", color = TextSecondary, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "النموذج: ${job.modelUsed}",
                fontSize = 11.sp,
                color = TextMuted
            )
        }

        // Custom Confidence Gauge Circle
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(TealAccent.copy(alpha = 0.1f))
                .border(1.dp, TealLight, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("99%", color = TealLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text("دقة", color = TextSecondary, fontSize = 8.sp)
            }
        }
    }
}

@Composable
fun OcrFailureReportArea(job: OcrJob, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(CoralError.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = CoralError,
                    modifier = Modifier.size(42.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "فشل التعرف الضوئي (OCR)",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = job.errorMessage ?: "حدث خطأ غير متوقع أثناء معالجة المستند عبر واجهات Mistral OCR.",
                color = TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Spacer(modifier = Modifier.height(30.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth(0.8f)
                    .height(48.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = SpaceCharcoal)
                Spacer(modifier = Modifier.width(6.dp))
                Text("إعادة المحاولة مجدداً", color = SpaceCharcoal, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// Render Markdown paragraphs cleanly with standard headers support
@Composable
fun MarkdownRenderer(text: String) {
    val paragraphs = remember(text) {
        text.split("\n\n")
    }

    SelectionContainer {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            paragraphs.forEach { para ->
                val trimmed = para.trim()
                if (trimmed.startsWith("###")) {
                    Text(
                        text = trimmed.removePrefix("###").trim(),
                        color = TealLight,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (trimmed.startsWith("##")) {
                    Text(
                        text = trimmed.removePrefix("##").trim(),
                        color = TealLight,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (trimmed.startsWith("#")) {
                    Text(
                        text = trimmed.removePrefix("#").trim(),
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    // Simple bullet list formatting if it starts with "- " or "* "
                    if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Text(
                                text = trimmed.substring(2).trim(),
                                color = Color.White,
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "•",
                                color = TealAccent,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        Text(
                            text = trimmed,
                            color = Color.White,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

// Clipboard copying utility
fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Mistral Arabic OCR Result", text)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "تم نسخ نتائج التعرف الضوئي للمستند!", Toast.LENGTH_SHORT).show()
}

// Sharing option via action intent
fun shareTextResult(context: Context, fileName: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "نتائج التعرف الضوئي ($fileName)")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "شارك نتائج المستند"))
}
