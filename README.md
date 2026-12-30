# DownTube

تطبيق أندرويد صغير بواجهة عربية: تلزق لينك فيديو (يوتيوب أو أي موقع يدعمه المحرك)، تختار فيديو بأي جودة أو صوت MP3، والملف يتحفظ على الموبايل.
من غير إعلانات ولا اشتراك ولا سيرفر.

## التحميل

الـAPK في صفحة الريلز: [Releases](../../releases/latest) — ملف `DownTube-1.0.apk`.

- نسخة شخصية للتركيب اليدوي (sideload)، مش على Google Play.
- معمارية واحدة: `arm64-v8a` فقط.
- أقل إصدار: أندرويد 7.0 (minSdk 24).
- التثبيت: نزّل الـAPK وافتحه، ولازم تسمح لمرة واحدة بالتثبيت من مصادر غير معروفة.

## البناء

    gradle assembleRelease     # أو: gradle test لو عايز تشغّل الاختبارات

محتاج Gradle 7.6.4 (الريبو مش فيه wrapper) و Android Gradle Plugin 7.4.2 و Android SDK 33 و build-tools 33.0.2 و JDK 17.
التوقيع بيقرأ إعداداته من ملف خارج الشجرة (`/workspace/keys/downtube.properties`) — مفيش مفاتيح توقيع في الريبو، ومحدش يقدر يبني نسخة متطابقة التوقيع من غيرها.

## المحرك والرخصة

التطبيق يستخدم [youtubedl-android](https://github.com/yausername/youtubedl-android) (yt-dlp + Python + ffmpeg مدمجين في الـAPK)،
عبر الحزمة `io.github.junkfood02.youtubedl-android:library:0.18.1` و`:ffmpeg:0.18.1`.
المكتبة تحت رخصة **GPL-3.0**، وبالتالي التطبيق كله منشور تحت GPL-3.0، والكود المصدري الكامل موجود في الريبو ده التزاماً بالرخصة. نص الرخصة في ملف [LICENSE](LICENSE).

الخط المستخدم في الواجهة **Tajawal**، تحت رخصة SIL Open Font License 1.1.

## ملاحظة

التطبيق أداة تحميل. استخدمه في تحميل محتوى ليك حق فيه أو مسموح بتحميله. المسؤولية على المستخدم.

---

## English

Small Android app with an Arabic UI: paste a video link (YouTube or any site the engine supports), pick a video quality or MP3 audio, and the file is saved to the phone. No ads, no subscription, no server.

This is a personal sideload build, `arm64-v8a` only, Android 7.0+. Download `DownTube-1.0.apk` from the Releases page, open it, and allow install from unknown sources once.

Built on [youtubedl-android](https://github.com/yausername/youtubedl-android) (`io.github.junkfood02.youtubedl-android:library:0.18.1` and `:ffmpeg:0.18.1`), which is **GPL-3.0**; this app is therefore released under GPL-3.0 and the full source is in this repository. See [LICENSE](LICENSE).

UI font: **Tajawal**, SIL Open Font License 1.1.

Download only content you own or are allowed to download.
