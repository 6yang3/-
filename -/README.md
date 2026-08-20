# 智能扫描相机

基于 JuZiScan（桔子扫描）二次开发，整合 Photon Camera 色彩引擎的 Android 扫描应用。

## 功能特性

- **智能扫描拼接**：利用 MLKit OCR 自动识别页码，按顺序拼接多页文档
- **徕卡色彩滤镜**：移植 Photon Camera 的 LUT 色彩引擎，支持实时预览和后期处理
- **iOS 风格 UI**：Jetpack Compose 实现的全屏相机界面和底部功能转盘
- **自动化构建**：GitHub Actions 自动编译签名 Release APK

## 技术栈

- Kotlin + Jetpack Compose
- CameraX（相机预览）
- OpenCV 4.13.0（图像处理）
- MLKit Text Recognition Chinese 16.0.1（OCR 页码识别）
- 自定义 LUT 色彩引擎（.cube 格式）

## 系统要求

- Android 11+（API 30）
- 编译环境：JDK 17、Android SDK 36

## 快速开始

### 1. 克隆仓库

```bash
git clone https://github.com/6yang3/-.git
cd -
```

### 2. Android Studio 打开

1. 使用 Android Studio Hedgehog (2023.1.1) 或更高版本
2. File → Open → 选择项目根目录
3. 等待 Gradle 同步完成（首次约 5-10 分钟）
4. 连接真机或启动模拟器（API 30+）
5. 点击 Run 运行

### 3. 命令行构建

```bash
# Debug 版本
./gradlew assembleDebug

# Release 版本（需要签名配置）
./gradlew assembleRelease
```

## 项目结构

```
-/
├── app/
│   ├── build.gradle.kts          # 应用级构建配置
│   └── src/main/
│       ├── java/cn/yuandianai/juziscan/
│       │   ├── utils/
│       │   │   └── SmartStitcher.kt      # 智能拼接（OCR 页码识别）
│       │   ├── filter/
│       │   │   ├── ColorProcessor.kt     # LUT 色彩引擎
│       │   │   └── CameraPreviewFilter.kt # 实时预览滤镜
│       │   └── ui/
│       │       ├── CameraScreen.kt       # 主相机界面
│       │       ├── FunctionWheel.kt      # 底部功能转盘
│       │       ├── GalleryScreen.kt      # 相册界面
│       │       └── theme/
│       │           └── iOSTheme.kt       # iOS 风格主题
│       ├── assets/luts/
│       │   ├── leica_vivid.cube          # 徕卡鲜艳 LUT
│       │   └── leica_natural.cube        # 徕卡自然 LUT
│       └── AndroidManifest.xml
├── .github/workflows/
│   └── build.yml                 # GitHub Actions 自动构建
├── build.gradle.kts              # 项目级构建配置
├── settings.gradle.kts
└── gradle/libs.versions.toml     # 依赖版本目录
```

## 编译调试指南

### 常见错误及修复

#### 1. Gradle 同步失败：依赖下载超时

**错误信息**：`Could not resolve all files for configuration ':app:classpath'`

**修复方案**：
```bash
# 编辑 gradle.properties，添加国内镜像
echo "systemProp.http.proxyHost=mirrors.aliyun.com" >> gradle.properties
echo "systemProp.http.proxyPort=80" >> gradle.properties
```

或在 `settings.gradle.kts` 中替换仓库源：
```kotlin
repositories {
    maven { url = uri("https://maven.aliyun.com/repository/google") }
    maven { url = uri("https://maven.aliyun.com/repository/central") }
    google()
    mavenCentral()
}
```

#### 2. OpenCV 初始化失败

**错误信息**：`java.lang.UnsatisfiedLinkError: dlopen failed: library "libopencv_java4.so" not found`

**修复方案**：
确保 `app/build.gradle.kts` 中 NDK 配置正确：
```kotlin
ndk {
    abiFilters += listOf("arm64-v8a")
}
```

并在 `MainActivity.onCreate()` 中初始化：
```kotlin
if (!OpenCVLoader.initDebug()) {
    Log.e("OpenCV", "OpenCV 初始化失败")
}
```

#### 3. MLKit OCR 模型下载失败

**错误信息**：`com.google.mlkit.common.MlKitException: Waiting for the text recognition model to be downloaded`

**修复方案**：
确保网络畅通，MLKit 会自动下载模型。如需离线使用，可在 `AndroidManifest.xml` 中声明：
```xml
<meta-data
    android:name="com.google.mlkit.vision.DEPENDENCIES"
    android:value="ocr_chinese" />
```

#### 4. CameraX 权限崩溃

**错误信息**：`java.lang.SecurityException: Permission Denial: starting Intent`

**修复方案**：
确保在 `CameraScreen.kt` 中动态请求权限：
```kotlin
val permissions = arrayOf(Manifest.permission.CAMERA)
if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
    != PackageManager.PERMISSION_GRANTED) {
    ActivityCompat.requestPermissions(activity, permissions, 1001)
}
```

#### 5. Compose 版本冲突

**错误信息**：`Duplicate class androidx.compose.xxx found in modules`

**修复方案**：
确保使用 BOM 统一管理 Compose 版本：
```kotlin
implementation(platform("androidx.compose:compose-bom:2026.02.01"))
implementation("androidx.compose.ui:ui")
implementation("androidx.compose.material3:material3")
```

### 真机调试步骤

1. **开启开发者选项**
   - 设置 → 关于手机 → 连续点击"版本号"7 次
   - 返回设置 → 开发者选项 → 开启"USB 调试"

2. **连接设备**
   ```bash
   adb devices
   # 应显示设备序列号
   ```

3. **安装 APK**
   ```bash
   ./gradlew installDebug
   # 或手动安装
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

4. **查看日志**
   ```bash
   adb logcat | grep -E "SmartStitcher|ColorProcessor|CameraScreen"
   ```

## 自动化构建（GitHub Actions）

### 配置签名

1. **生成 Keystore**
   ```bash
   keytool -genkey -v -keystore release.keystore \
     -alias my-key -keyalg RSA -keysize 2048 -validity 10000 \
     -storepass your_store_password -keypass your_key_password
   ```

2. **Base64 编码 Keystore**
   ```bash
   base64 release.keystore > keystore_base64.txt
   ```

3. **配置 GitHub Secrets**
   - 进入仓库 Settings → Secrets and variables → Actions
   - 添加以下 Secrets：
     - `KEYSTORE_BASE64`：`keystore_base64.txt` 内容
     - `KEYSTORE_PASSWORD`：`your_store_password`
     - `KEY_ALIAS`：`my-key`
     - `KEY_PASSWORD`：`your_key_password`

### 触发构建

推送代码到 `main` 或 `master` 分支自动触发：
```bash
git push origin main
```

构建完成后在 Actions 页面下载 APK Artifacts。

## 使用说明

### 智能扫描拼接

1. 打开应用，切换到"扫描模式"
2. 对准文档拍摄多张照片
3. 点击"拼接"按钮，系统自动识别页码并排序
4. OCR 失败时进入手动排序界面，拖拽调整顺序
5. 点击"完成"生成最终 PDF

### 徕卡滤镜

1. 在相机界面点击底部"滤镜"按钮
2. 选择"徕卡鲜艳"或"徕卡自然"
3. 实时预览效果，点击快门拍照
4. 或在相册中选择照片，点击"应用徕卡滤镜"进行后期处理

## 许可证

本项目基于 JuZiScan（Apache 2.0）二次开发，仅供个人学习使用。

## 致谢

- [JuZiScan](https://github.com/ucmao/juziscan) - 基础扫描框架
- [Photon Camera](https://github.com/zhaezhao/photon-camera) - LUT 色彩引擎灵感来源
