# فهرس مكتبة المجالات التعليمية — Scrip 2026

هذا الفهرس مولّد من ملف الفهرس الفعلي `assets/education-domains/catalog.json` ويعرض ملفات العائلات الموجودة في المستودع.

## ملخص المكتبة

| المؤشر | القيمة |
|---|---:|
| العائلات التعليمية | 40 |
| مسارات التعلم المركبة | 10,000 |
| المسارات في العائلة | 250 |
| مواصفات الرسومات لكل مسار | 8 |
| مواصفات 3D لكل مسار | 3 |
| خطط الأنيميشن لكل مسار | 3 |
| سيناريوهات المحاكاة لكل مسار | 3 |

## قائمة العائلات

| # | العائلة بالعربية | English family | المسارات | ملف البيانات |
|---:|---|---|---:|---|
| 01 | الطب البشري | Medicine | 250 | `families/01-medicine.json` |
| 02 | طب الأسنان | Dentistry | 250 | `families/02-dentistry.json` |
| 03 | التمريض | Nursing | 250 | `families/03-nursing.json` |
| 04 | الإسعاف الأولي | First Aid | 250 | `families/04-first-aid.json` |
| 05 | الصيدلة | Pharmacy | 250 | `families/05-pharmacy.json` |
| 06 | علم الأحياء | Biology | 250 | `families/06-biology.json` |
| 07 | الكيمياء | Chemistry | 250 | `families/07-chemistry.json` |
| 08 | الفيزياء | Physics | 250 | `families/08-physics.json` |
| 09 | الرياضيات | Mathematics | 250 | `families/09-mathematics.json` |
| 10 | علوم الحاسوب | Computer Science | 250 | `families/10-computer-science.json` |
| 11 | هندسة البرمجيات | Software Engineering | 250 | `families/11-software.json` |
| 12 | الذكاء الاصطناعي | Artificial Intelligence | 250 | `families/12-artificial-intelligence.json` |
| 13 | الأمن السيبراني | Cybersecurity | 250 | `families/13-cybersecurity.json` |
| 14 | الهندسة الكهربائية | Electrical Engineering | 250 | `families/14-electrical-engineering.json` |
| 15 | الهندسة الميكانيكية | Mechanical Engineering | 250 | `families/15-mechanical-engineering.json` |
| 16 | الهندسة المدنية | Civil Engineering | 250 | `families/16-civil-engineering.json` |
| 17 | العمارة | Architecture | 250 | `families/17-architecture.json` |
| 18 | تقنيات السيارات | Automotive Technology | 250 | `families/18-automotive.json` |
| 19 | الطيران | Aviation | 250 | `families/19-aviation.json` |
| 20 | الزراعة | Agriculture | 250 | `families/20-agriculture.json` |
| 21 | الطب البيطري | Veterinary Science | 250 | `families/21-veterinary.json` |
| 22 | العلوم البيئية | Environmental Science | 250 | `families/22-environment.json` |
| 23 | علوم الأرض | Geoscience | 250 | `families/23-geology.json` |
| 24 | علم الفلك | Astronomy | 250 | `families/24-astronomy.json` |
| 25 | إدارة الأعمال | Business | 250 | `families/25-business.json` |
| 26 | المحاسبة | Accounting | 250 | `families/26-accounting.json` |
| 27 | التمويل | Finance | 250 | `families/27-finance.json` |
| 28 | الاقتصاد | Economics | 250 | `families/28-economics.json` |
| 29 | القانون | Law | 250 | `families/29-law.json` |
| 30 | علوم التربية | Education | 250 | `families/30-education.json` |
| 31 | تعليم اللغات | Language Learning | 250 | `families/31-languages.json` |
| 32 | الأدب | Literature | 250 | `families/32-literature.json` |
| 33 | الشعر | Poetry | 250 | `families/33-poetry.json` |
| 34 | الفنون البصرية | Visual Arts | 250 | `families/34-visual-arts.json` |
| 35 | الموسيقى | Music | 250 | `families/35-music.json` |
| 36 | التصميم | Design | 250 | `families/36-design.json` |
| 37 | التجميل والعناية | Beauty and Cosmetics | 250 | `families/37-beauty.json` |
| 38 | الطهي وفنون الطعام | Culinary Arts | 250 | `families/38-culinary.json` |
| 39 | علوم الرياضة | Sports Science | 250 | `families/39-sports.json` |
| 40 | اللوجستيات وسلاسل الإمداد | Logistics | 250 | `families/40-logistics.json` |

## بنية المجلد

- `manifest.json`: الأعداد والإصدار وقواعد مواصفات كل سجل.
- `catalog.json`: قائمة العائلات ومسارات ملفات JSON.
- `schema/domain.schema.json`: مخطط التحقق من بنية المسار.
- `families/`: ملفات البيانات التفصيلية، ملف منفصل لكل عائلة.
- `ANDROID_INTEGRATION.md`: شرح ربط البيانات بتطبيق Kotlin/Android.
- `README.md`: شرح المكتبة وأدوات التحقق والتصدير.

## الوصول من التطبيق

المحمّل `EducationDomainRepository` يقرأ الفهرس أولاً، ثم يحمّل ملف العائلة التي يطلبها المستخدم فقط. لا يحتاج إلى تحميل ملفات العائلات الأربعين كلها عند فتح المكتبة.

## أوامر التحقق والتصدير

من جذر المستودع:

```bash
python tools/validate_education_domains.py
python tools/export_media_production_queue.py
```

الأمر الأول يتحقق من JSON والمخطط والمعرّفات وأعداد المواصفات. الأمر الثاني يصدر طابور المهام المتوقع إنتاجها من المواصفات، ولا ينشئ الصور أو النماذج أو الفيديوهات تلقائياً.
