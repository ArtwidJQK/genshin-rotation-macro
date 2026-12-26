package com.artwidj.genshinmacro.ui.editor

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artwidj.genshinmacro.domain.model.Rotation
import com.artwidj.genshinmacro.domain.model.RotationSamples
import com.artwidj.genshinmacro.domain.storage.RotationJsonCodec
import com.artwidj.genshinmacro.domain.storage.StorageResult
import com.artwidj.genshinmacro.ui.components.AmbientBackground
import com.artwidj.genshinmacro.ui.components.GlassCard
import com.artwidj.genshinmacro.ui.components.GlassPill
import com.artwidj.genshinmacro.ui.components.GlassPrimaryButton
import com.artwidj.genshinmacro.ui.components.ScreenHeader
import com.artwidj.genshinmacro.ui.theme.AppPalette

@Composable
fun RotationListScreen(
    rotations: List<Rotation>,
    activeRotationId: String?,
    storageWarning: String?,
    onClearWarning: () -> Unit,
    onCreateNew: () -> Unit,
    onEdit: (Rotation) -> Unit,
    onDuplicate: (String) -> StorageResult<Rotation>,
    onDelete: (String) -> StorageResult<Unit>,
    onSelectActive: (String) -> Unit,
    onExportAll: () -> String,
    onExportOne: (String) -> StorageResult<String>,
    onImportJson: (String) -> StorageResult<Int>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var deleteCandidate by remember { mutableStateOf<Rotation?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var exportPreview by remember { mutableStateOf<String?>(null) }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        feedbackMessage = "Đã sao chép JSON vào bộ nhớ tạm."
    }

    AmbientBackground(glowAlpha = 0.10f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ScreenHeader(
                title = "Chuỗi thao tác",
                subtitle = "${rotations.size} chuỗi đã lưu cục bộ",
                onBack = onBack,
                trailing = {
                    GlassPill(text = "JSON", tint = AppPalette.Accent, horizontalPadding = 10)
                }
            )

            if (!storageWarning.isNullOrBlank()) {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(storageWarning, color = AppPalette.Warning, fontSize = 12.sp, lineHeight = 17.sp)
                        Text(
                            "Đóng cảnh báo",
                            color = AppPalette.Accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.clickable(onClick = onClearWarning)
                        )
                    }
                }
            }

            if (!feedbackMessage.isNullOrBlank()) {
                GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12) {
                    Text(feedbackMessage!!, color = AppPalette.Accent, fontSize = 12.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassPrimaryButton(
                    text = "＋ Tạo mới",
                    highlighted = true,
                    onClick = onCreateNew,
                    modifier = Modifier.weight(1f)
                )
                GlassPrimaryButton(
                    text = "Nhập JSON",
                    onClick = {
                        importText = ""
                        showImportDialog = true
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14) {
                Text("Bản mẫu · Mavuika", color = AppPalette.PrimaryText, fontWeight = FontWeight.Medium)
                Text("16 bước · 17 action · ngang. Tọa độ gốc; hãy kiểm tra vùng đo trên thiết bị.", color = AppPalette.SecondaryText, fontSize = 12.sp)
                GlassPrimaryButton("Thêm bản mẫu", onClick = {
                    val sample = RotationSamples.mavuika()
                    feedbackMessage = when (val result = onImportJson(RotationJsonCodec.encodeSingle(sample))) {
                        is StorageResult.Success -> "Đã thêm Mavuika. Không thay thế chuỗi đang có."
                        is StorageResult.Error -> result.message
                    }
                }, modifier = Modifier.fillMaxWidth())
            }
            if (rotations.isNotEmpty()) {
                GlassPrimaryButton(
                    text = "Xuất tất cả (JSON)",
                    onClick = {
                        exportPreview = onExportAll()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (rotations.isEmpty()) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Chưa có chuỗi thao tác nào", color = AppPalette.PrimaryText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Text(
                            "Chạm 'Tạo mới' để thêm các bước và cử chỉ theo tọa độ chuẩn hóa, hoặc nhập tệp JSON đã xuất trước đó.",
                            color = AppPalette.SecondaryText,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            } else {
                rotations.forEach { rotation ->
                    val isActive = rotation.id == activeRotationId
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        rotation.name,
                                        color = AppPalette.PrimaryText,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${rotation.steps.size} bước · Hướng ${rotation.orientation.displayName}",
                                        color = AppPalette.SecondaryText,
                                        fontSize = 12.sp
                                    )
                                }
                                if (isActive) {
                                    GlassPill(text = "ĐANG CHỌN", tint = AppPalette.Accent, horizontalPadding = 10)
                                }
                            }

                            if (rotation.description.isNotBlank()) {
                                Text(
                                    rotation.description,
                                    color = AppPalette.SecondaryText,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniChip(
                                    text = if (isActive) "Đã chọn" else "Chọn chạy",
                                    accent = isActive,
                                    onClick = {
                                        onSelectActive(rotation.id)
                                        feedbackMessage = "Đã chọn '${rotation.name}' cho bảng nổi."
                                    }
                                )
                                MiniChip(text = "Sửa", onClick = { onEdit(rotation) })
                                MiniChip(
                                    text = "Nhân bản",
                                    onClick = {
                                        when (val r = onDuplicate(rotation.id)) {
                                            is StorageResult.Success -> feedbackMessage = "Đã nhân bản '${r.value.name}'."
                                            is StorageResult.Error -> feedbackMessage = r.message
                                        }
                                    }
                                )
                                MiniChip(
                                    text = "Xuất",
                                    onClick = {
                                        when (val r = onExportOne(rotation.id)) {
                                            is StorageResult.Success -> exportPreview = r.value
                                            is StorageResult.Error -> feedbackMessage = r.message
                                        }
                                    }
                                )
                                MiniChip(
                                    text = "Xóa",
                                    danger = true,
                                    onClick = { deleteCandidate = rotation }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = AppPalette.SurfaceGlass.copy(1f),
            title = { Text("Xóa chuỗi thao tác?", color = AppPalette.PrimaryText) },
            text = {
                Text(
                    "Bạn có chắc muốn xóa '${target.name}' (${target.steps.size} bước)? Thao tác này không thể hoàn tác.",
                    color = AppPalette.SecondaryText
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    when (val r = onDelete(target.id)) {
                        is StorageResult.Success -> feedbackMessage = "Đã xóa '${target.name}'."
                        is StorageResult.Error -> feedbackMessage = r.message
                    }
                    deleteCandidate = null
                }) {
                    Text("Xóa", color = AppPalette.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Hủy", color = AppPalette.SecondaryText)
                }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = AppPalette.SurfaceGlass.copy(1f),
            title = { Text("Nhập chuỗi từ JSON", color = AppPalette.PrimaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Dán JSON schema v1, v2 hoặc v3. Dữ liệu lỗi sẽ bị từ chối và không ảnh hưởng tới chuỗi hiện có.",
                        color = AppPalette.SecondaryText,
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = importText,
                        onValueChange = { importText = it },
                        placeholder = { Text("{\"schemaVersion\": 3, ...}") },
                        maxLines = 8,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppPalette.Accent,
                            unfocusedBorderColor = AppPalette.BorderGlass,
                            focusedTextColor = AppPalette.PrimaryText,
                            unfocusedTextColor = AppPalette.PrimaryText
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when (val r = onImportJson(importText)) {
                        is StorageResult.Success -> {
                            feedbackMessage = "Đã nhập thành công ${r.value} chuỗi thao tác."
                            showImportDialog = false
                        }
                        is StorageResult.Error -> {
                            feedbackMessage = "Nhập thất bại: ${r.message}"
                            showImportDialog = false
                        }
                    }
                }) {
                    Text("Nhập", color = AppPalette.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Hủy", color = AppPalette.SecondaryText)
                }
            }
        )
    }

    exportPreview?.let { json ->
        AlertDialog(
            onDismissRequest = { exportPreview = null },
            containerColor = AppPalette.SurfaceGlass.copy(1f),
            title = { Text("Xuất dữ liệu JSON", color = AppPalette.PrimaryText) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Bạn có thể sao chép nội dung này để lưu dự phòng.",
                        color = AppPalette.SecondaryText,
                        fontSize = 12.sp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.35f))
                            .padding(10.dp)
                    ) {
                        Text(json, color = AppPalette.PrimaryText, fontSize = 10.sp, lineHeight = 14.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    copyToClipboard("RotationMacroExport", json)
                    exportPreview = null
                }) {
                    Text("Sao chép", color = AppPalette.Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { exportPreview = null }) {
                    Text("Đóng", color = AppPalette.SecondaryText)
                }
            }
        )
    }
}

@Composable
private fun MiniChip(
    text: String,
    accent: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        danger -> AppPalette.Danger.copy(alpha = 0.14f)
        accent -> AppPalette.Accent.copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.06f)
    }
    val fg = when {
        danger -> AppPalette.Danger
        accent -> AppPalette.Accent
        else -> AppPalette.PrimaryText
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Text(text, color = fg, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}
