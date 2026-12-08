# PDF Studio Pro — Android (Kotlin + Jetpack Compose)

100+ ta rasmdan sifatli PDF yaratish va katta hajmli PDF fayllarni sifatni saqlagan holda maksimal kichraytirish uchun **Clean Architecture + MVVM** asosida yozilgan Android ilova.

## Asosiy imkoniyatlar
- **Loyiha tizimi:** «Kamera» yoki «Xotira» bosilganda fayl nomi kiritiladi (`Fizika` → `Fizika1` avtomatik raqamlash) va barcha rasmlar shu loyihada saqlanadi.
- **100+ rasm bilan xavfsiz ishlash:** Rasmlar avtomatik optimizatsiya qilinib lokal xotirada saqlanadi (RAM to‘lib qolmaydi).
- **Qirqish (Crop), Aylantirish va Format:** Har bir rasmni qirqish, 90° aylantirish, «Asl o‘lcham» yoki «A4» formatini tanlash, Oq-qora (Scan) filtri.
- **2 versiyali saqlash va Siqish:** Loyiha ichida ham *Asl PDF*, ham *Siqilgan PDF* saqlanadi. 1-sahifadan to‘g‘ridan-to‘g‘ri 2-sahifaga («PDF Siqish»ga) yuborish mumkin.
- **Loyihalar bo‘limi:** Barcha oxirgi fayllar ro‘yxati, ularni davom ettirish, siqish, yuklab olish (Downloads) va ulashish.

## APK yig‘ish (Android Studio shart emas)
1. Arxivdagi barcha fayllarni GitHub repozitoriyangizga yuklang.
2. GitHub'da **Actions → Build & Test Android APK** avtomatik ishga tushib, unit testlarni tekshiradi va tayyor `.apk` faylni yig‘ib beradi.
