---
name: project-cleanup-packaging
description: Android 项目清理构建产物和打包源码的最佳实践
source: auto-sight
---

## 场景

项目开发完成后，需要清理不必要的文件（构建缓存、工具配置等），合并文档，并打包源码供分享或备份。

## 清理清单

### 1. 构建产物（必须删除）

```bash
# Gradle 构建缓存
rm -rf build/
rm -rf app/build/
rm -rf data/build/
rm -rf ui/build/
rm -rf core/build/

# Gradle 守护进程缓存
rm -rf .gradle/
rm -rf .gradle-daemon/

# Kotlin 编译缓存
rm -rf .kotlin/
```

### 2. IDE 配置（按需删除）

```bash
# IntelliJ/Android Studio
rm -rf .idea/
rm -rf *.iml

# VS Code
rm -rf .vscode/
```

### 3. Agent 工具配置（按需删除）

```bash
# Qwen Code
rm -rf .qwen/

# Qoder
rm -rf .qoder/

# Skills
rm -rf skills/
rm -f skills-lock.json

# Agents
rm -rf .agents/
```

### 4. 无关目录（按需删除）

```bash
# 项目中无关的遗留目录
rm -rf lua/          # AndroLua 遗留
rm -rf frontend/     # 空目录
```

### 5. 保留的文件

```
✅ 源代码: app/, core/, data/, ui/
✅ 构建配置: build.gradle, settings.gradle, gradle.properties, local.properties
✅ Gradle Wrapper: gradlew, gradlew.bat, gradle/
✅ 文档: AGENTS.md, README.md
✅ 资源: app/src/main/res/, ui/src/main/assets/
```

## 打包命令

### 1. 排除不需要的文件

```bash
# 使用 zip 的 -x 参数排除
zip -r 书签浏览器源码.zip . \
  -x "*/build/*" \
  -x "*/.gradle/*" \
  -x "*/.gradle-daemon/*" \
  -x "*/.kotlin/*" \
  -x "*/.idea/*" \
  -x "*.iml" \
  -x "*/lua/*" \
  -x "*/.qwen/*" \
  -x "*/.qoder/*" \
  -x "*/skills/*" \
  -x "skills-lock.json" \
  -x "*/.agents/*" \
  -x "*/.vscode/*" \
  -x "*/frontend/*"
```

### 2. 打包前检查

```bash
# 查看将要打包的文件数量
find . -type f \
  -not -path "*/build/*" \
  -not -path "*/.gradle/*" \
  | wc -l

# 查看总大小
du -sh --exclude='build' --exclude='.gradle' .
```

### 3. 验证打包结果

```bash
# 查看 zip 内容
unzip -l 书签浏览器源码.zip | tail -5

# 查看文件数量
unzip -l 书签浏览器源码.zip | grep -c "files"
```

## 构建 APK

### 1. Debug 构建

```bash
# 使用 gradlew
chmod +x gradlew
./gradlew assembleDebug

# 或使用 gradle
gradle assembleDebug
```

### 2. APK 位置

```
app/build/outputs/apk/debug/app-debug.apk
```

### 3. 复制到方便的位置

```bash
cp app/build/outputs/apk/debug/app-debug.apk /path/to/书签浏览器-debug.apk
```

## 常见陷阱

1. **不要删除 `gradle/wrapper/`** — 这是 Gradle Wrapper 的必要文件
2. **不要删除 `local.properties`** — 包含 Android SDK 路径
3. **不要删除 `.gitignore`** — 版本控制需要
4. **打包前先构建** — 确保代码没有编译错误
5. **检查 zip 文件大小** — 通常 Android 项目源码应该 < 1MB

## 文档合并

如果有多个文档文件，可以合并：

```bash
# 检查文档文件
ls -la *.md

# 合并（如果有多个）
cat README.md AGENTS.md > COMBINED.md
```

但通常保留单独的文件更好，因为：
- `README.md` — 项目介绍
- `AGENTS.md` — AI 代理指引
- `CHANGELOG.md` — 版本历史
