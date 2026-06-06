# ReadLater App - Complete Setup Guide

## Quick Start (5 minutes)

### 1. Install Android Studio
Download from: https://developer.android.com/studio
- Choose your OS (Windows/Mac/Linux)
- Install with default settings
- Launch Android Studio

### 2. Open the Project
```
1. Launch Android Studio
2. Click "Open"
3. Navigate to the ReadLaterApp folder
4. Click "OK"
5. Wait for Gradle sync (2-3 minutes)
```

### 3. Run the App
```
1. Connect Android device OR start emulator
2. Click green "Run" button (▶️)
3. Select your device
4. Wait for build and install
5. App launches automatically
```

## Detailed Setup

### Prerequisites Checklist
- ✅ Android Studio Hedgehog (2023.1.1+)
- ✅ JDK 17 (bundled with Android Studio)
- ✅ 10 GB free disk space
- ✅ Internet connection (for initial setup)

### Setting Up Android Emulator

If you don't have a physical device:

1. **Open Device Manager**
   - Tools > Device Manager

2. **Create Virtual Device**
   - Click "Create Device"
   - Select "Pixel 6" (recommended)
   - Click "Next"

3. **Download System Image**
   - Select "Tiramisu" (Android 13, API 33)
   - Click "Download"
   - Wait for download
   - Click "Finish"

4. **Configure Device**
   - Name: "Pixel_6_API_33"
   - Click "Finish"

5. **Launch Emulator**
   - Click ▶️ next to your device
   - Wait for boot (1-2 minutes)

### Building the Project

#### First Build
```bash
# In Android Studio Terminal
./gradlew clean build

# Expected: BUILD SUCCESSFUL in ~2-5 minutes
```

#### Debug Build (for testing)
```bash
./gradlew assembleDebug

# Output: app/build/outputs/apk/debug/app-debug.apk
# Install: adb install app-debug.apk
```

#### Release Build (for distribution)
```bash
./gradlew assembleRelease

# Note: Requires signing key (see Signing section)
```

### Project Configuration

#### Gradle Sync Issues
If Gradle sync fails:
```
1. File > Invalidate Caches
2. Restart Android Studio
3. Delete .gradle folder
4. Tools > SDK Manager > Update Android SDK
5. Sync again
```

#### Dependency Issues
```gradle
# Check app/build.gradle
# All dependencies should auto-download
# If not, manually refresh:
```
Tools > Gradle > Refresh Dependencies

### Running on Physical Device

#### Enable Developer Options
```
1. Go to Settings > About Phone
2. Tap "Build Number" 7 times
3. Go back to Settings > System
4. Open "Developer Options"
5. Enable "USB Debugging"
```

#### Connect Device
```
1. Connect via USB
2. Authorize computer on device
3. Device appears in Android Studio toolbar
4. Select device and click Run
```

#### Wireless Debugging (Android 11+)
```
1. Enable "Wireless Debugging" in Developer Options
2. Pair device:
   adb pair <IP>:<PORT>
3. Connect:
   adb connect <IP>:<PORT>
```

## App Signing (for Release)

### Generate Signing Key
```bash
keytool -genkey -v -keystore readlater.keystore \
  -alias readlater -keyalg RSA -keysize 2048 \
  -validity 10000
```

### Configure Signing
Create `keystore.properties`:
```properties
storePassword=YOUR_STORE_PASSWORD
keyPassword=YOUR_KEY_PASSWORD
keyAlias=readlater
storeFile=path/to/readlater.keystore
```

Add to `app/build.gradle`:
```gradle
android {
    signingConfigs {
        release {
            storeFile file(keystoreProperties['storeFile'])
            storePassword keystoreProperties['storePassword']
            keyAlias keystoreProperties['keyAlias']
            keyPassword keystoreProperties['keyPassword']
        }
    }
    buildTypes {
        release {
            signingConfig signingConfigs.release
        }
    }
}
```

## Testing

### Unit Tests
```bash
./gradlew test

# Run specific test
./gradlew test --tests SavedItemTest
```

### Instrumented Tests (on device)
```bash
./gradlew connectedAndroidTest
```

### Manual Testing Checklist
- [ ] Add article via URL
- [ ] Add content via share
- [ ] Read article in reader mode
- [ ] Favorite an item
- [ ] Archive an item
- [ ] Search functionality
- [ ] Filter by type
- [ ] Delete item
- [ ] Scroll position saved
- [ ] Offline reading works

## Customization

### Change App Name
`res/values/strings.xml`:
```xml
<string name="app_name">YourAppName</string>
```

### Change Package Name
1. Right-click package in Project view
2. Refactor > Rename
3. Update `AndroidManifest.xml`
4. Sync Gradle

### Change App Icon
1. Right-click `res` folder
2. New > Image Asset
3. Choose icon type
4. Configure and generate
5. Icons created in `mipmap-*` folders

### Change Theme Colors
`res/values/colors.xml`:
```xml
<color name="pocket_red">#YOUR_COLOR</color>
```

## Troubleshooting

### Build Fails

**Error: SDK not found**
```
Solution:
1. File > Project Structure
2. Set SDK location
3. Sync Gradle
```

**Error: Kotlin version mismatch**
```
Solution:
1. Update kotlin_version in build.gradle
2. Tools > Kotlin > Configure Updates
3. Sync Gradle
```

**Error: R not found**
```
Solution:
1. Build > Clean Project
2. Build > Rebuild Project
3. File > Invalidate Caches > Restart
```

### Runtime Errors

**App crashes on launch**
```
Check Logcat:
1. View > Tool Windows > Logcat
2. Look for red error messages
3. Filter by "Error" or "Exception"
```

**Database errors**
```
Solution:
1. Uninstall app
2. Reinstall (clears database)
3. Or: Clear app data in Settings
```

**Network errors**
```
Check:
1. AndroidManifest.xml has INTERNET permission
2. Device has internet connection
3. URL is valid and accessible
```

## Performance Optimization

### Reduce APK Size
```gradle
android {
    buildTypes {
        release {
            minifyEnabled true
            shrinkResources true
            proguardFiles getDefaultProguardFile(
                'proguard-android-optimize.txt'
            ), 'proguard-rules.pro'
        }
    }
}
```

### Enable R8 (Code Shrinking)
Enabled by default in release builds.

### Optimize Images
- Use WebP instead of PNG/JPG
- Compress images before adding
- Use vector drawables when possible

## Database Management

### View Database
Using Android Studio:
```
1. View > Tool Windows > App Inspection
2. Select "Database Inspector"
3. Select running app
4. View readlater_database
```

Using Command Line:
```bash
# Copy database from device
adb pull /data/data/com.readlater/databases/readlater_database .

# Open with SQLite
sqlite3 readlater_database
sqlite> .tables
sqlite> SELECT * FROM saved_items;
```

### Backup Database
```bash
# Backup
adb backup -f backup.ab -noapk com.readlater

# Restore
adb restore backup.ab
```

### Database Migrations
When modifying SavedItem entity:
```kotlin
@Database(
    entities = [SavedItem::class],
    version = 2,  // Increment version
    exportSchema = false
)
```

Add migration:
```kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE saved_items ADD COLUMN new_field TEXT")
    }
}
```

## Advanced Configuration

### ProGuard Rules
`proguard-rules.pro`:
```proguard
# Keep Room entities
-keep class com.readlater.data.** { *; }

# Keep Gson
-keep class com.google.gson.** { *; }

# Keep Jsoup
-keep class org.jsoup.** { *; }
```

### Build Variants
Add custom build flavors:
```gradle
android {
    flavorDimensions "version"
    productFlavors {
        free {
            dimension "version"
            applicationIdSuffix ".free"
        }
        premium {
            dimension "version"
            applicationIdSuffix ".premium"
        }
    }
}
```

## CI/CD Setup

### GitHub Actions Example
`.github/workflows/android.yml`:
```yaml
name: Android CI

on:
  push:
    branches: [ main ]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
    - uses: actions/checkout@v2
    - name: Set up JDK 17
      uses: actions/setup-java@v2
      with:
        java-version: '17'
        distribution: 'adopt'
    - name: Build with Gradle
      run: ./gradlew build
```

## Resources

### Official Documentation
- Android Developer: https://developer.android.com
- Kotlin: https://kotlinlang.org
- Room Database: https://developer.android.com/training/data-storage/room
- Material Design: https://material.io

### Libraries Documentation
- Coil: https://coil-kt.github.io/coil/
- Jsoup: https://jsoup.org/
- Kotlin Coroutines: https://kotlinlang.org/docs/coroutines-guide.html

### Community
- Stack Overflow: [android] tag
- Reddit: r/androiddev
- Android Developers Discord

## Next Steps

After successful setup:
1. ✅ Test all core features
2. ✅ Customize theme/branding
3. ✅ Add additional features
4. ✅ Optimize performance
5. ✅ Create release build
6. ✅ Test on multiple devices

Congratulations! Your ReadLater app is ready to use! 🎉
