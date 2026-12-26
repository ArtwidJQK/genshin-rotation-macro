package com.artwidj.genshinmacro.ui.gesturetest

import android.os.SystemClock
import androidx.compose.runtime.collectAsState
import com.artwidj.genshinmacro.di.AppContainer
import com.artwidj.genshinmacro.domain.engine.Stroke
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.artwidj.genshinmacro.domain.engine.GestureCommand
import com.artwidj.genshinmacro.domain.engine.GestureDispatcher
import com.artwidj.genshinmacro.domain.engine.GestureResult
import com.artwidj.genshinmacro.domain.engine.ScreenPoint
import com.artwidj.genshinmacro.domain.engine.ServiceConnectionState
import com.artwidj.genshinmacro.ui.components.AmbientBackground
import com.artwidj.genshinmacro.ui.components.GlassCard
import com.artwidj.genshinmacro.ui.components.GlassPill
import com.artwidj.genshinmacro.ui.components.GlassPrimaryButton
import com.artwidj.genshinmacro.ui.components.ScreenHeader
import com.artwidj.genshinmacro.ui.theme.AppPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GestureTestScreen(
    connectionState: ServiceConnectionState,
    enabledInSettings: Boolean,
    gestureDispatcher: GestureDispatcher,
    onOpenAccessibilitySettings: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val hostView = LocalView.current

    var tapTargetCenter by remember { mutableStateOf<Offset?>(null) }
    var holdTargetCenter by remember { mutableStateOf<Offset?>(null) }

    var tapCount by remember { mutableIntStateOf(0) }
    var tapPressed by remember { mutableStateOf(false) }
    var holdCount by remember { mutableIntStateOf(0) }
    var holdPressed by remember { mutableStateOf(false) }
    var lastHoldDurationMs by remember { mutableLongStateOf(0L) }
    var dispatchBusy by remember { mutableStateOf(false) }

    val logs = remember { mutableStateListOf<String>() }
    fun addLog(entry: String) {
        logs.add(0, entry)
        if (logs.size > 16) logs.removeAt(logs.lastIndex)
    }

    val execution by AppContainer.executionCoordinator.state.collectAsState()
    var pending by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val available = connectionState.connected && !dispatchBusy && !execution.phase.isActive

    fun test(kind: String, command: () -> GestureCommand?) {
        if (!available || dispatchBusy) return
        dispatchBusy = true
        pending = scope.launch {
            try {
                delay(180)
                val next = command()
                if (next == null || !hostView.hasWindowFocus() ||
                    AppContainer.executionCoordinator.state.value.phase.isActive) {
                    addLog("Hãy giữ cả hai đích trong vùng hiển thị và dừng chuỗi.")
                } else addLog(formatResult(kind, gestureDispatcher.dispatch(next)))
            } finally {
                dispatchBusy = false
            }
        }
    }

    fun Offset.screen() = ScreenPoint(x, y)

    AmbientBackground(glowAlpha = if (connectionState.connected) 0.17f else 0.08f) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenHeader(
                title = "Thử cử chỉ",
                subtitle = "Môi trường kiểm thử tách biệt",
                onBack = onBack,
                trailing = {
                    GlassPill(
                        text = if (connectionState.connected) "KẾT NỐI" else "CHƯA BẬT",
                        tint = if (connectionState.connected) AppPalette.Accent else AppPalette.Warning,
                        horizontalPadding = 10
                    )
                }
            )

            // Consent & minimal capability disclosure card
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Quyền Trợ năng (chỉ gửi thao tác chạm)",
                        color = AppPalette.PrimaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "Dịch vụ chỉ bật khả năng canPerformGestures=true để gửi cử chỉ do bạn chủ động kích hoạt. " +
                            "Không đọc nội dung màn hình, không theo dõi sự kiện ứng dụng khác, không truy cập bộ nhớ trò chơi.",
                        color = AppPalette.SecondaryText,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    Text(
                        connectionState.lastEventMessage,
                        color = if (connectionState.connected) AppPalette.Accent else AppPalette.Warning,
                        fontSize = 12.sp
                    )
                    if (!connectionState.connected && enabledInSettings) {
                        Text(
                            "Gợi ý OriginOS: Dịch vụ đã bật trong Cài đặt nhưng hệ thống chưa kết nối lại. Hãy tắt rồi bật lại dịch vụ trong Cài đặt Trợ năng.",
                            color = AppPalette.Info,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                    GlassPrimaryButton(
                        text = if (connectionState.connected) "Mở cài đặt Trợ năng" else "Bật dịch vụ Trợ năng",
                        onClick = onOpenAccessibilitySettings,
                        highlighted = !connectionState.connected,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Controlled targets
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Vùng đích kiểm thử (trong ứng dụng)",
                        color = AppPalette.PrimaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (tapPressed) AppPalette.Accent.copy(alpha = 0.28f)
                                    else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    1.dp,
                                    if (tapPressed) AppPalette.Accent else AppPalette.BorderGlass,
                                    RoundedCornerShape(20.dp)
                                )
                                .onGloballyPositioned { coords ->
                                    val visible = coords.boundsInWindow()
                                    tapTargetCenter = if (visible.width >= coords.size.width - 1 &&
                                        visible.height >= coords.size.height - 1)
                                        visible.center + coords.positionOnScreen() - coords.positionInWindow() else null
                                }
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        tapPressed = true
                                        val up = waitForUpOrCancellation()
                                        tapPressed = false
                                        if (up != null) {
                                            tapCount += 1
                                            addLog("Đích TAP nhận chạm (#$tapCount).")
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("MỤC TIÊU TAP", color = AppPalette.Accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                Text("$tapCount", color = AppPalette.PrimaryText, fontSize = 26.sp, fontWeight = FontWeight.Medium)
                                Text("lần chạm", color = AppPalette.SecondaryText, fontSize = 11.sp)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (holdPressed) AppPalette.Info.copy(alpha = 0.30f)
                                    else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    1.dp,
                                    if (holdPressed) AppPalette.Info else AppPalette.BorderGlass,
                                    RoundedCornerShape(20.dp)
                                )
                                .onGloballyPositioned { coords ->
                                    val visible = coords.boundsInWindow()
                                    holdTargetCenter = if (visible.width >= coords.size.width - 1 &&
                                        visible.height >= coords.size.height - 1)
                                        visible.center + coords.positionOnScreen() - coords.positionInWindow() else null
                                }
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        val startMs = SystemClock.elapsedRealtime()
                                        holdPressed = true
                                        val up = waitForUpOrCancellation()
                                        holdPressed = false
                                        val elapsed = (SystemClock.elapsedRealtime() - startMs).coerceAtLeast(0L)
                                        lastHoldDurationMs = elapsed
                                        if (up != null) {
                                            holdCount += 1
                                            addLog("Đích HOLD nhận giữ ${elapsed} ms (#$holdCount).")
                                        } else {
                                            addLog("Đích HOLD bị hủy sau ${elapsed} ms.")
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("MỤC TIÊU HOLD", color = AppPalette.Info, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                Text("${lastHoldDurationMs} ms", color = AppPalette.PrimaryText, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                                Text("$holdCount lần giữ", color = AppPalette.SecondaryText, fontSize = 11.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassPrimaryButton(
                            text = "Thử TAP", enabled = available, highlighted = true,
                            onClick = { test("TAP") { tapTargetCenter?.let { GestureCommand.Tap(it.screen()) } } },
                            modifier = Modifier.weight(1f)
                        )
                        GlassPrimaryButton(
                            text = "Thử HOLD", enabled = available, highlighted = true,
                            onClick = { test("HOLD") { holdTargetCenter?.let { GestureCommand.Hold(it.screen(),800) } } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    GlassPrimaryButton("Thử đồng thời · TAP + HOLD", {
                        test("TAP + HOLD") {
                            val tap = tapTargetCenter ?: return@test null
                            val hold = holdTargetCenter ?: return@test null
                            GestureCommand.Batch(listOf(Stroke(listOf(tap.screen()),50), Stroke(listOf(hold.screen()),800)))
                        }
                    }, Modifier.fillMaxWidth(), enabled = available)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GlassPrimaryButton(
                            text = "Hủy thử", enabled = dispatchBusy,
                            danger = true,
                            onClick = {
                                pending?.cancel()
                                addLog("Đã gửi yêu cầu hủy thao tác chờ.")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        GlassPrimaryButton(
                            text = "Xóa nhật ký",
                            onClick = {
                                logs.clear()
                                tapCount = 0
                                holdCount = 0
                                lastHoldDurationMs = 0L
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        "Giới hạn API Android: Lệnh dispatchGesture đơn lẻ đã gửi sang hệ thống không có API hủy giữa chừng an toàn tuyệt đối (không tạo chạm giả). Hủy thử chỉ ngừng chờ phản hồi.",
                        color = AppPalette.SecondaryText.copy(alpha = 0.8f),
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            // Callback log
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Nhật ký phản hồi (${logs.size})",
                        color = AppPalette.PrimaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (logs.isEmpty()) {
                        Text(
                            "Chưa có sự kiện. Bật dịch vụ Trợ năng rồi chạm Thử TAP hoặc Thử HOLD.",
                            color = AppPalette.SecondaryText,
                            fontSize = 12.sp
                        )
                    } else {
                        logs.forEach { entry ->
                            Text(
                                text = "• $entry",
                                color = AppPalette.SecondaryText,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatResult(kind: String, result: GestureResult): String = when (result) {
    is GestureResult.Completed -> "$kind OK (${result.elapsedMs} ms)"
    is GestureResult.Failed -> "$kind LỖI [${result.reason}]: ${result.message}"
}
