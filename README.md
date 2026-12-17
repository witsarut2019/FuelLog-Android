# FuelLog — Android Fuel & Car Expense Tracker (Fuelio-inspired)

แอป Android สำหรับบันทึกค่าน้ำมัน คำนวณอัตราสิ้นเปลือง และจัดการค่าใช้จ่ายเกี่ยวกับรถยนต์ พัฒนาด้วย **Kotlin + Jetpack Compose + Material 3 + Room Database + WorkManager** รองรับ **ภาษาไทยและภาษาอังกฤษ (TH/EN)**

## Features / ฟีเจอร์หลัก

- **Multi-Vehicle Support (รองรับรถยนต์หลายคัน)**: เพิ่ม/แก้ไข/สลับรถยนต์หลายคันได้ทันที พร้อมสีประจำรถ ทะเบียน ประเภทน้ำมัน และเลขไมล์
- **Fuel Log & Full-to-Full Consumption (บันทึกน้ำมันแบบ Fuelio)**:
  - คำนวณอัตโนมัติระหว่าง ลิตร / ราคาต่อลิตร / ราคารวม
  - คำนวณ `km/L`, `L/100km`, และ `฿/km` รองรับ **Partial fill-up** (สะสมลิตรจนถึงรอบเต็มถัง) และ **Missed previous**
- **Monthly Consumption Trend Line Chart (กราฟเส้นแนวโน้มอัตราสิ้นเปลืองรายเดือน)**:
  - กราฟเส้น Jetpack Compose Canvas แสดงแนวโน้ม `km/L` รายเดือน พร้อมแตะเลือกดูรายละเอียดแต่ละเดือนได้
- **Car Expenses by Category (ค่าใช้จ่ายอื่นๆ เกี่ยวกับรถ)**:
  - รองรับ 10 หมวดหมู่ (เช็กระยะ, ประกันภัย/พ.ร.บ., ภาษีรถ, ล้างรถ, ค่าจอดรถ, ค่าทางด่วน, ยาง/แบต, อุปกรณ์ตกแต่ง, ค่าปรับ, อื่นๆ) พร้อมกราฟสัดส่วนค่าใช้จ่าย
- **Service, Tax & PRB Reminders (แจ้งเตือนเช็กระยะ / ต่อ พ.ร.บ.)**:
  - ตั้งแจ้งเตือนตามวันที่และ/หรือเลขไมล์ พร้อมระบบทำซ้ำอัตโนมัติ (เช่น ทุก 6 เดือน หรือทุก 10,000 กม.) และแจ้งเตือนผ่าน Notification รายวันด้วย WorkManager
- **Fuelio-Compatible CSV Export & Import (ส่งออก/นำเข้า CSV แบบ Fuelio)**:
  - รองรับรูปแบบ Multi-section CSV ของ Fuelio (`## Vehicle`, `## Log`, `## CostCategories`, `## Costs`) ผ่าน Android Storage Access Framework (SAF)
- **Bilingual TH / EN**: สลับภาษาไทย–อังกฤษได้ทันทีในแอป

## Tech Stack

- **Language**: Kotlin 2.0
- **UI**: Jetpack Compose + Material 3
- **Database**: Room (`v2` with `MIGRATION_1_2`) + DataStore Preferences
- **Background Tasks**: WorkManager (`ReminderNotificationWorker`)
- **Min SDK**: 26 (Android 8.0) | **Target / Compile SDK**: 35

## Build & Test

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```
