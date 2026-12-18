package com.yunqian.bookmark.ui.screen

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Description
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val PREFS_NAME = "app_prefs"
private const val KEY_AGREED = "user_agreed"

fun isFirstLaunch(context: Context): Boolean {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return !prefs.getBoolean(KEY_AGREED, false)
}

fun setAgreed(context: Context) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KEY_AGREED, true)
        .apply()
}

@Composable
fun FirstLaunchScreen(onAgreed: () -> Unit) {
    val context = LocalContext.current
    var agreed by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val appIcon = remember {
                    context.packageManager.getApplicationIcon(context.packageName)
                }
                Image(
                    bitmap = (appIcon as android.graphics.drawable.BitmapDrawable).bitmap.asImageBitmap(),
                    contentDescription = "应用图标",
                    modifier = Modifier.size(80.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "欢迎使用书签助手",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "v2.0.0",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Scrollable agreement content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 用户协议
                AgreementCard(
                    icon = Icons.Filled.Description,
                    title = "用户协议"
                ) {
                    AgreementText("""
                        1. 服务条款的接受
                        使用本应用即表示您同意本协议的所有条款。如您不同意，请停止使用本应用。

                        2. 服务说明
                        本应用提供书签管理、浏览器浏览等功能。我们有权根据实际情况调整服务内容。

                        3. 用户行为规范
                        您承诺不利用本应用从事违法违规活动，不干扰服务的正常运行。

                        4. 知识产权
                        本应用的知识产权归开发者所有。未经许可，不得复制、修改或传播。

                        5. 免责声明
                        本应用按"现状"提供，不提供任何明示或暗示的保证。在法律允许范围内，开发者不承担任何直接或间接损失的责任。

                        6. 协议变更
                        我们保留随时修改本协议的权利，修改后的协议一经发布即生效。
                    """.trimIndent())
                }

                // 隐私政策
                AgreementCard(
                    icon = Icons.Filled.Security,
                    title = "隐私政策"
                ) {
                    AgreementText("""
                        1. 信息收集
                        我们仅收集您主动提供的书签数据（标题、网址）。

                        2. 信息使用
                        书签数据仅存储在本地设备，不会上传至任何服务器。

                        3. 权限说明
                        本应用可能需要以下权限：
                        • 存储权限：用于导入导出书签文件

                        4. 信息保护
                        我们采取合理的安全措施保护您的数据，所有敏感信息仅存储在本地。

                        5. 第三方服务
                        本应用不依赖任何第三方服务处理您的数据。

                        6. 政策更新
                        我们保留更新本政策的权利，更新后会通过应用内通知告知。
                    """.trimIndent())
                }

                // 免责申明
                AgreementCard(
                    icon = Icons.Filled.Info,
                    title = "免责申明"
                ) {
                    AgreementText("""
                        1. 本应用为开源免费工具，仅供学习交流使用。

                        2. 导入导出功能仅作为数据管理工具，不对数据完整性做任何保证。

                        3. 建议用户定期备份重要数据，因数据丢失造成的损失开发者不承担责任。

                        4. 本应用不收集任何用户隐私数据，所有数据均存储在本地设备。
                    """.trimIndent())
                }

                Spacer(Modifier.height(8.dp))
            }

            // Bottom section with checkbox and button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Agreement checkbox
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { agreed = !agreed }
                        .padding(vertical = 8.dp)
                ) {
                    Checkbox(
                        checked = agreed,
                        onCheckedChange = { agreed = it }
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "我已阅读并同意以上全部内容",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Confirm button
                Button(
                    onClick = {
                        if (agreed) {
                            setAgreed(context)
                            onAgreed()
                        }
                    },
                    enabled = agreed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                ) {
                    Text("同意并继续", fontSize = 16.sp)
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun AgreementCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun AgreementText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        lineHeight = 20.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}
