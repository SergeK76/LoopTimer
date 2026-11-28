[English](README.md) · [Русский](README.ru.md) · [Español](README.es.md) · [Português](README.pt.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [简体中文](README.zh-CN.md) · [**हिन्दी**](README.hi.md) · [Italiano](README.it.md)

# LoopTimer

Android के लिए एक सरल चक्रीय इंटरवल टाइमर। इसमें हर चक्र की पुष्टि, बार-बार अलर्ट और 3D ऑर्बिट या क्लासिक काउंटडाउन डिस्प्ले उपलब्ध हैं।

## सुविधाएँ

* **हर चक्र की पुष्टि करें:** `00:00` पर टाइमर रुककर पुष्टि की प्रतीक्षा करता है और अलर्ट दोहराता है। ऐप या नोटिफ़िकेशन में **OK** दबाएँ। **STOP** से सत्र समाप्त होता है।
* **इंटरवल सेट करें:** स्क्रॉल व्हील से घंटे (`00–23`), मिनट (`00–59`) और सेकंड (`00–59`) चुनें या प्रीसेट इस्तेमाल करें।
* **सत्र देखें:** मौजूदा चक्र, पुष्टि की प्रतीक्षा की स्थिति और कुल बीता समय देखें।
* **अलर्ट की आवाज़ चुनें:** सिस्टम अलार्म, नोटिफ़िकेशन और रिंगटोन सुनकर चुनें, या डिवाइस से ऑडियो फ़ाइल चुनें।
* **वाइब्रेशन और फ़्लैश:** अलर्ट के लिए वाइब्रेशन या कैमरा फ़्लैश चालू करें। वाइब्रेशन का परीक्षण भी कर सकते हैं।
* **स्क्रीन नियंत्रित करें:** अलर्ट शुरू होने पर स्क्रीन जगाएँ या टाइमर चलते समय स्क्रीन चालू रखें।
* **डिस्प्ले और थीम चुनें:** 3D ऑर्बिट या क्लासिक अंक, हल्की या गहरी थीम।
* **9 भाषाएँ:** अंग्रेज़ी, रूसी, स्पैनिश, पुर्तगाली, जर्मन, फ़्रेंच, सरलीकृत चीनी, हिंदी और इतालवी।
* **बैकग्राउंड में चलता है:** फ़ोरग्राउंड सर्विस और WakeLock लॉक स्क्रीन पर टाइमर चालू रखते हैं।

## स्थानीय रूप से APK बनाएँ

JDK 17 और Android SDK Platform 34 के साथ Build Tools 34.0.0 चाहिए। Android SDK को Android Studio से इंस्टॉल किया जा सकता है। पहली बार चलाने पर Gradle Wrapper, Gradle 8.7 डाउनलोड करेगा। अगर Gradle को Android SDK न मिले, तो प्रोजेक्ट की मुख्य डायरेक्टरी के `local.properties` में उसका पथ दें (`sdk.dir=/path/to/Android/Sdk`)। यह स्थानीय फ़ाइल Git से बाहर रखी जाती है।

प्रोजेक्ट की मुख्य डायरेक्टरी से चलाएँ:

* macOS / Linux: `./gradlew assembleDebug`
* Windows: `gradlew.bat assembleDebug`

APK यहाँ बनेगी: `app/build/outputs/apk/debug/app-debug.apk`।
ऊपर दिया गया स्थानीय बिल्ड डेवलपमेंट के लिए है। GitHub Actions जैसी ही सिग्नेचर वाली अपडेट बनाने के लिए `~/.android/looptimer/` में प्रोजेक्ट की साइनिंग कुंजी कॉन्फ़िगर करें और `prepareReleaseApk` चलाएँ।
साइन की गई APK यहाँ मिलेगी: `app/build/outputs/distribution/`.

## GitHub Actions से APK डाउनलोड करें

`main` ब्रांच अपडेट होने पर GitHub अपने आप बिल्ड चलाता है। प्रकाशित APK [Releases](https://github.com/SergeK76/LoopTimer/releases) में मिलेंगे। मैन्युअल बिल्ड के लिए:

1. **Actions** टैब खोलें और **Build Android APK** चुनें।
2. **Run workflow** दबाएँ, `main` ब्रांच चुनें और बिल्ड शुरू करें।
3. बिल्ड सफल होने पर `LoopTimer_<version>` artifact डाउनलोड करें। इसमें `LoopTimer_<version>.apk` होगा।
4. Android डिवाइस पर archive खोलकर APK इंस्टॉल करें। Android उस स्रोत से इंस्टॉल की अनुमति माँग सकता है।
5. बैकग्राउंड में टाइमर बेहतर चलाने के लिए नोटिफ़िकेशन की अनुमति दें और LoopTimer की battery setting **Unrestricted** करें।

## प्रोजेक्ट संरचना

* `app/src/main/java/com/example/looptimer/` — ऐप स्क्रीन, टाइमर सर्विस, सेटिंग और अनुवाद।
* `app/src/main/res/` — Android संसाधन और ऐप आइकन।
* `gradle/wrapper/`, `gradlew` और `gradlew.bat` — Gradle Wrapper।
* `.github/workflows/build_apk.yml` — APK बनाने और प्रकाशित करने का workflow।
