# AirMouse Pro 🖐️

کۆنترۆڵی مۆبایلی Android بە ئاماژەی دەست — بەبێ دەستلێدانی شاشە.
کێرسەرێکی ئاسمانی بە کامێرای پێشەوە دەجوڵێنرێت و کلیک / سکڕۆڵ / گەڕانەوە
لەسەر هەموو ئەپەکان (TikTok، وێبگەڕ، …) جێبەجێ دەکات.

## چۆن کاردەکات (Architecture)

| بەش | تەکنەلۆژیا | ئەرک |
|-----|-----------|------|
| `MainActivity.kt` | MethodChannel | پردی نێوان Flutter و Kotlin، ڕێگەپێدان، Start/Stop |
| `HandTrackingService.kt` | Foreground Service + CameraX | کامێرا، نەرمکردنەوەی کێرسەر، مەکینەی دۆخی ئاماژەکان |
| `HandLandmarkerHelper.kt` | MediaPipe Tasks Vision | ناسینەوەی ٢١ خاڵی دەست (GPU، فۆڵباک بۆ CPU) |
| `GestureMapper.kt` | پێکهاتەی پاک | گۆڕینی خاڵەکان بۆ پۆز (POINT/PINCH/…) |
| `CursorOverlay.kt` | WindowManager Overlay | کێرسەری لەسەر هەموو ئەپەکان + ڕەنگی دۆخ |
| `GestureAccessibilityService.kt` | AccessibilityService | جێبەجێکردنی tap / longPress / swipe / back / home |
| `lib/` | Flutter | ڕووکاری کوردی، onboarding، ڕێگەپێدان، ڕێکخستن، privacy |

## ئاماژەکان (Gestures)

| ئاماژە | کردار |
|--------|-------|
| 👆 تەنها پەنجەی شەهادە | جوڵاندنی کێرسەر |
| 🤏 گەورە + ناوەڕاست | لایک (دوو جار لێدان) |
| 🖐️ لەپی کراوە | کلیک |
| 🤏 گەورە + ئەنگوستیلە | ڕاگرتن (Long press) |
| 🤏 گەورە + شەهادە | سکڕۆڵ بۆ خوارێ |
| 🤏 گەورە + قچک | سکڕۆڵ بۆ سەرەوە |
| ✊ مست | گەڕانەوە (Back) |

## دۆخی ڕەنگەکانی کێرسەر

- 🟣 مۆڕ = بێکار
- 🔵 شین = ئامادە بۆ کلیک
- 🟢 سەوز = کلیک
- 🟠 پرتەقاڵی = سکڕۆڵ
- 🔴 سوور = کردار (گەڕانەوە/سەرەکی)

## دەستپێکردن

```bash
flutter pub get
flutter run                  # دیبەگ
flutter build apk --release
```

مۆدێلی MediaPipe لە `android/app/src/main/assets/hand_landmarker.task` دانراوە.
ئەگەر نەبوو، دایبگرە:

```bash
curl -L -o android/app/src/main/assets/hand_landmarker.task \
  https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task
```

## پێش بڵاوکردنەوە (Google Play)

1. لە `android/app/build.gradle.kts` کلیلی ڕاستەقینەی (keystore) خۆت دابنێ لەبری `debug`.
2. بۆ AccessibilityService پێویستە فۆرمی **Permissions Declaration** لە Play Console پڕبکەیتەوە
   و ڤیدیۆیەکی بەکارهێنان بنێریت — چونکە بۆ مەبەستی گەشتیاری (accessibility) بەکاردێت.
3. `flutter build appbundle --release` بۆ دروستکردنی `.aab`.
