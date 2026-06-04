package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.JobStatus
import com.example.data.model.OcrJob
import com.example.data.model.OcrStats
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrDashboardScreen(
    stats: OcrStats,
    jobsList: List<OcrJob>,
    onNavigateToScan: () -> Unit,
    onViewDetail: (Long) -> Unit,
    onDeleteJob: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    var showDeleteAllDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.app_name),
                        fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.testTag("app_title")
                    )
                },
                actions = {
                    if (jobsList.isNotEmpty()) {
                        IconButton(
                            onClick = { showDeleteAllDialog = true },
                            modifier = Modifier.testTag("clear_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "حذف جميع المستندات",
                                tint = CoralError
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SpaceCharcoal
                )
            )
        },
        floatingActionButton = {
            LargeFloatingActionButton(
                onClick = onNavigateToScan,
                containerColor = TealAccent,
                contentColor = SpaceCharcoal,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .padding(8.dp)
                    .testTag("add_document_fab")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DocumentScanner,
                        contentDescription = "مسح ضوئي جديد",
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "مسح دقيق",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        },
        containerColor = SpaceCharcoal
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(SpaceCharcoal)
        ) {
            // Stats Header
            StatsHeaderGrid(stats)

            // History Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "سجل معالجة المستندات",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "العدد: ${jobsList.size}",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            }

            // Documents List or Empty State
            if (jobsList.isEmpty()) {
                EmptyStateView(onNavigateToScan)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    items(jobsList, key = { it.id }) { job ->
                        JobItemCard(
                            job = job,
                            onClick = { onViewDetail(job.id) },
                            onDelete = { onDeleteJob(job.id) }
                        )
                    }
                }
            }
        }
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = {
                Text(
                    text = "حذف السجل بالكامل؟",
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Text(
                    text = "هل أنت متأكد من رغبتك في مسح جميع المستندات ومعالجات التعرف الضوئي (OCR) المخزنة محلياً بالكامل؟ لا يمكن التراجع عن هذا الإجراء.",
                    color = TextSecondary,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAll()
                        showDeleteAllDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralError)
                ) {
                    Text("نعم، احذف الكل", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text("إلغاء", color = Color.White)
                }
            },
            containerColor = DarkCard
        )
    }
}

@Composable
fun StatsHeaderGrid(stats: OcrStats) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StatCard(
            title = "المستندات",
            value = stats.totalDocuments.toString(),
            icon = Icons.Default.Description,
            color = TealAccent,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            title = "بنجاح (OCR)",
            value = stats.successfulRuns.toString(),
            icon = Icons.Default.CheckCircle,
            color = TealLight,
            modifier = Modifier.weight(1f)
        )
        StatCard(
            title = "الكلمات",
            value = formatWordCount(stats.overallWordsRecognized),
            icon = Icons.Default.Translate,
            color = SoftGold,
            modifier = Modifier.weight(1.2f)
        )
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        border = BorderStroke(1.dp, DeepBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = value,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun JobItemCard(
    job: OcrJob,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val formattedDate = remember(job.createdAt) {
        val sdf = SimpleDateFormat("yyyy/MM/dd | hh:mm a", Locale("ar"))
        sdf.format(Date(job.createdAt))
    }
    val sizeText = remember(job.fileSize) {
        val kb = job.fileSize / 1024.0
        if (kb > 1024) String.format(Locale.getDefault(), "%.2f MB", kb / 1024.0)
        else String.format(Locale.getDefault(), "%.1f KB", kb)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = { showMenu = true }
            )
            .testTag("job_card_${job.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        border = BorderStroke(1.dp, if (job.status == JobStatus.PROCESSING) TealLight else DeepBorder)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // File Type Badge
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(DeepBorder, SpaceCharcoal)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val isPdf = job.fileType.contains("pdf")
                    Icon(
                        imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Image,
                        contentDescription = null,
                        tint = if (isPdf) CoralError else TealLight,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Metadata Details
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.fileName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = Alignment.Start.let { TextAlign.Right } // Default RTL
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sizeText,
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                        Divider(
                            modifier = Modifier
                                .height(10.dp)
                                .padding(horizontal = 6.dp)
                                .width(1.dp),
                            color = TextMuted
                        )
                        Text(
                            text = formattedDate,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Status indication
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    StatusBadge(job.status)
                    if (job.status == JobStatus.PROCESSING) {
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = job.progress,
                            color = TealAccent,
                            trackColor = DeepBorder,
                            modifier = Modifier
                                .width(60.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                modifier = Modifier.background(DarkCard)
            ) {
                DropdownMenuItem(
                    text = { Text("حذف المستند", color = CoralError, fontWeight = FontWeight.Bold) },
                    onClick = {
                        onDelete()
                        showMenu = false
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = CoralError)
                    }
                )
            }
        }
    }
}

@Composable
fun StatusBadge(status: JobStatus) {
    val config = when (status) {
        JobStatus.PENDING -> Triple("قيد الانتظار", SoftGold, SoftGold.copy(alpha = 0.12f))
        JobStatus.PROCESSING -> Triple("معالجة ورصف", TealAccent, TealAccent.copy(alpha = 0.12f))
        JobStatus.SUCCESS -> Triple("ناجح", TealLight, TealLight.copy(alpha = 0.12f))
        JobStatus.FAILED -> Triple("فشل", CoralError, CoralError.copy(alpha = 0.12f))
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(config.third)
            .border(0.5.dp, config.second, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = config.first,
            color = config.second,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun EmptyStateView(onNavigateToScan: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(bottom = 80.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(RoundedCornerShape(32.dp))
                    .background(TealAccent.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = TealAccent,
                    modifier = Modifier.size(46.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "لا توجد مستندات معالجة بعد",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "ابدأ بمسح وتعرف ضوئي ذكي فائق الدقة (OCR) للغة العربية للملفات الورقية، ملفات PDF، والصور باستخدام ذكاء Mistral OCR الاستثنائي.",
                fontSize = 14.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onNavigateToScan,
                colors = ButtonDefaults.buttonColors(containerColor = TealAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, tint = SpaceCharcoal)
                Spacer(modifier = Modifier.width(6.dp))
                Text("اختر مستنداً للبدء", color = SpaceCharcoal, fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun formatWordCount(words: Int): String {
    return when {
        words >= 1_000_000 -> String.format(Locale.getDefault(), "%.1fM", words / 1_000_000.0)
        words >= 1_000 -> String.format(Locale.getDefault(), "%.1fK", words / 1_000.0)
        else -> words.toString()
    }
}
