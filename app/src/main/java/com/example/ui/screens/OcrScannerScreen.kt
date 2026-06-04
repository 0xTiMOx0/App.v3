package com.example.ui.screens

import android.net.Uri
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.BuildConfig
import com.example.data.model.JobStatus
import com.example.data.model.OcrJob
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrScannerScreen(
    processingJob: OcrJob?,
    onStartOcr: (Uri, String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("") }
    var selectedFileSize by remember { mutableStateOf(0L) }
    var selectedModel by remember { mutableStateOf("ocr-latest") }

    // Check custom environment secret setup guidelines
    val apiKey = BuildConfig.MISTRAL_API_KEY
    val isDummyKey = apiKey == "MY_MISTRAL_API_KEY" || apiKey == "MY_MISTRAL_API_KEY_DEFAULT_VALUE" || apiKey.isBlank()

    // Pickers launchers
    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedUri = uri
            val metadata = getFileMetadata(context, uri)
            selectedFileName = metadata.first
            selectedFileSize = metadata.second
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("بدء معالجة جديدة (OCR)", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SpaceCharcoal)
            )
        },
        containerColor = SpaceCharcoal
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SpaceCharcoal)
                .padding(20.dp)
        ) {
            if (processingJob != null && processingJob.status == JobStatus.PROCESSING) {
                // Live Active Processing View
                ActiveProcessingView(job = processingJob)
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // API warning if keys are missing
                    if (isDummyKey) {
                        item {
                            ApiKeyWarningCard()
                        }
                    }

                    // Model Selection
                    item {
                        ModelSelectionCard(
                            selectedModel = selectedModel,
                            onModelChange = { selectedModel = it }
                        )
                    }

                    // Drag and Drop Area
                    item {
                        DropSelectorArea(
                            selectedFileName = selectedFileName,
                            selectedFileSize = selectedFileSize,
                            onPickFile = {
                                filePicker.launch(arrayOf("application/pdf", "image/*"))
                            }
                        )
                    }

                    // Upload guidelines info card
                    item {
                        CriteriaInfoCard()
                    }

                    // Launch Buttons or status retry
                    item {
                        Spacer(modifier = Modifier.height(12.dp))

                        val isReady = selectedUri != null && !isDummyKey
                        Button(
                            onClick = {
                                selectedUri?.let { uri ->
                                    onStartOcr(uri, selectedModel)
                                }
                            },
                            enabled = isReady,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("start_ocr_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TealAccent,
                                contentColor = SpaceCharcoal,
                                disabledContainerColor = DeepBorder,
                                disabledContentColor = TextMuted
                            )
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = if (isReady) SpaceCharcoal else TextMuted)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تشغيل المعالج الضوئي بـ Mistral", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }

                        if (selectedUri != null && isDummyKey) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "ملاحظة: الرجاء إضافة مفتاح API لـ Mistral في Secrets Panel أولاً لتفعيل الزر.",
                                color = CoralError,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ApiKeyWarningCard() {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CoralError.copy(alpha = 0.08f)),
        border = BorderStroke(1.dp, CoralError.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = CoralError,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "مفتاح API لـ Mistral OCR مفقود!",
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 15.sp
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "لحماية بياناتك، لم يتم كتابة المفتاح بشكل صلب. الرجاء التوجه إلى لوحة 'Secrets' في واجهة AI Studio وإضافة المفتاح بالاسم التالي:\n\nMISTRAL_API_KEY\n\nثم قم بإعادة تشغيل التطبيق ليتم تفعيله تلقائياً وبأمان كامل.",
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ModelSelectionCard(
    selectedModel: String,
    onModelChange: (String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        border = BorderStroke(1.dp, DeepBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "اختر نموذج الذكاء الاصطناعي",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = Color.White,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModelButton(
                    name = "Mistral OCR (الأحدث)",
                    id = "ocr-latest",
                    isSelected = selectedModel == "ocr-latest",
                    onClick = { onModelChange("ocr-latest") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun ModelButton(
    name: String,
    id: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) TealAccent.copy(alpha = 0.12f) else SpaceCharcoal)
            .border(
                1.5.dp,
                if (isSelected) TealAccent else DeepBorder,
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name,
            color = if (isSelected) TealLight else TextSecondary,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun DropSelectorArea(
    selectedFileName: String,
    selectedFileSize: Long,
    onPickFile: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(DarkCard)
            .border(
                width = 1.5.dp,
                color = if (selectedFileName.isNotEmpty()) TealLight else DeepBorder,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onPickFile)
            .padding(30.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (selectedFileName.isNotEmpty()) TealAccent.copy(alpha = 0.15f) else DeepBorder.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (selectedFileName.isNotEmpty()) Icons.Default.FilePresent else Icons.Default.CloudUpload,
                    contentDescription = null,
                    tint = if (selectedFileName.isNotEmpty()) TealLight else TextSecondary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (selectedFileName.isNotEmpty()) {
                Text(
                    text = selectedFileName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                val sizeText = remember(selectedFileSize) {
                    val kb = selectedFileSize / 1024.0
                    if (kb > 1024) String.format("%.2f MB", kb / 1024.0)
                    else String.format("%.1f KB", kb)
                }
                Text(
                    text = "حجم المستند المختار: $sizeText",
                    fontSize = 12.sp,
                    color = TealLight
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "انقر لتغيير أو اختيار ملف آخر",
                    fontSize = 11.sp,
                    color = TextMuted
                )
            } else {
                Text(
                    text = "انقر هنا لاختيار مستند من جهازك",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "الأنواع المدعومة: PDF والصور (PNG, JPG, WEBP)",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun CriteriaInfoCard() {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SpaceCharcoal),
        border = BorderStroke(1.dp, DeepBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "معايير الاستخدام الفائق:",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = TealLight,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(6.dp))
            BulletRow("يتكفل المعالج بـ دمج النصوص واستخراج الجداول العربية وعلمات التشكيل.")
            BulletRow("المستندات ذات الصفحات المتعددة تتم معالجتها تفرعياً لتقليص مدة الطلب.")
            BulletRow("يرشح تقليل حجم الصور لأصغر من 8MB لضمان سرعة إتمام الطلب.")
        }
    }
}

@Composable
fun BulletRow(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.End
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = TextSecondary,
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
}

@Composable
fun ActiveProcessingView(job: OcrJob) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(
                color = TealAccent,
                strokeWidth = 4.dp,
                modifier = Modifier.size(70.dp)
            )
            Spacer(modifier = Modifier.height(30.dp))
            Text(
                text = "جاري التعرف والتحليل الضوئي...",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = job.fileName,
                fontSize = 13.sp,
                color = TextSecondary,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Dynamic progression details
            val steps = remember(job.progress) {
                when {
                    job.progress < 0.3f -> "تحميل وقراءة المستند محلياً..."
                    job.progress < 0.6f -> "إرسال البيانات المشفرة إلى Mistral OCR..."
                    job.progress < 0.9f -> "استلام الـ Markdown وتفسير البنيوية العربية..."
                    else -> "رسم النتائج وحفظها في قاعدة البيانات..."
                }
            }

            Text(
                text = steps,
                color = TealLight,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Progress bar
            LinearProgressIndicator(
                progress = job.progress,
                color = TealAccent,
                trackColor = DeepBorder,
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${(job.progress * 100).toInt()}%",
                color = TextSecondary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// Extract name and size
private fun getFileMetadata(context: Context, uri: Uri): Pair<String, Long> {
    var name = "selected_document"
    var size = 0L
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIndex != -1) name = cursor.getString(nameIndex)
                if (sizeIndex != -1) size = cursor.getLong(sizeIndex)
            }
        }
    } catch (e: Exception) {
        // Fallback
    }
    return Pair(name, size)
}
