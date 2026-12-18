package com.yunqian.bookmark.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 用户协议与隐私政策 — 独立页面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserAgreementScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("用户协议与隐私政策") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // ── 用户协议 ──
            AgreementSection("用户协议") {
                AgreementItem("1. 服务条款的接受", "使用本应用即表示您同意本协议的所有条款。如您不同意，请停止使用本应用。")
                AgreementItem("2. 服务说明", "本应用提供书签管理、浏览器浏览等功能。我们有权根据实际情况调整服务内容。")
                AgreementItem("3. 用户行为规范", "您承诺不利用本应用从事违法违规活动，不干扰服务的正常运行。")
                AgreementItem("4. 知识产权", "本应用的知识产权归开发者所有。未经许可，不得复制、修改或传播。")
                AgreementItem("5. 免责声明", "本应用按「现状」提供，不提供任何明示或暗示的保证。在法律允许范围内，开发者不承担任何直接或间接损失的责任。")
                AgreementItem("6. 协议变更", "我们保留随时修改本协议的权利，修改后的协议一经发布即生效。")
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // ── 隐私政策 ──
            AgreementSection("隐私政策") {
                AgreementItem("1. 信息收集", "我们仅收集您主动提供的书签数据（标题、网址）。")
                AgreementItem("2. 信息使用", "书签数据仅存储在本地设备，不会上传至任何服务器。")
                AgreementItem("3. 权限说明", "本应用可能需要以下权限：\n• 存储权限：用于导入导出书签文件")
                AgreementItem("4. 信息保护", "我们采取合理的安全措施保护您的数据，所有敏感信息仅存储在本地。")
                AgreementItem("5. 第三方服务", "本应用不依赖任何第三方服务处理您的数据。")
                AgreementItem("6. 政策更新", "我们保留更新本政策的权利，更新后会通过应用内通知告知。")
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // ── 免责申明 ──
            AgreementSection("免责申明") {
                AgreementItem("1.", "本应用为开源免费工具，仅供学习交流使用。")
                AgreementItem("2.", "导入导出功能仅作为数据管理工具，不对数据完整性做任何保证。")
                AgreementItem("3.", "建议用户定期备份重要数据，因数据丢失造成的损失开发者不承担责任。")
                AgreementItem("4.", "本应用不收集任何用户隐私数据，所有数据均存储在本地设备。")
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun AgreementSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        content()
    }
}

@Composable
private fun AgreementItem(heading: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 22.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
