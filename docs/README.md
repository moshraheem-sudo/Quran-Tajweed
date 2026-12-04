# Tajweed Quran — مصحف التجويد

تطبيق Android Native احترافي ومستقل لعرض مصحف المدينة المنورة برواية حفص عن عاصم بألوان أحكام التجويد، مبني بلغة Kotlin وJetpack Compose وMaterial 3، ويعمل بالكامل دون إنترنت منذ أول تشغيل.

## البنية المعمارية

- `com.example.qurancore`: محرك مصحف وتجويد مستقل وقابل لإعادة الاستخدام كـ Android Library / AAR، غير مرتبط باسم التطبيق أو قاعدة بياناته أو ألوان هويته.
  - `model/QuranModels.kt`
  - `engine/TajweedEngine.kt` (تلوين وفق فهارس UTF-16 موثقة مع الحفاظ الكامل على اتصال الحروف والتشكيل)
  - `engine/ArabicNormalizer.kt` (تطبيع منفصل للبحث دون المساس بالرسم العثماني)
  - `data/QuranRepository.kt` (تحميل كسول + ذاكرة LRU للصفحات + تحميل مسبق للصفحات المجاورة)
  - `export/AyahImageRenderer.kt` (رسم بطاقة الآية بالخط القرآني والنص الحقيقي عبر Canvas)
- `com.example.data`: Room Database (المفضلة، العلامات المرجعية، التلاوات المحملة) + DataStore (إعدادات القراءة والثيمات وتخصيص ألوان التجويد).
- `com.example.audio`: Media3 ExoPlayer + `QuranPlaybackService` (`MediaSessionService`) + محمل تلاوات محلي عبر OkHttp.
- `shared/data/` و `app/src/main/assets/quran/`: بيانات موحدة موثقة ببصمة SHA-256 في `data_manifest.json`، قابلة لإعادة البناء عبر `tools/build_quran_dataset.py`.

## تنبيه شرعي ومراجعة متخصصة

تم استيراد النص القرآني ومواضع التجويد برمجياً من مصادر مفتوحة موثقة دون أي توليد بالذكاء الاصطناعي. ومع ذلك **لا يُدّعى اعتماد المصحف من جهة دينية متخصصة**، ويجب إجراء مراجعة بشرية متخصصة للنص والتلوين والشروحات قبل النشر على المتاجر.
