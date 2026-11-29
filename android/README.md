# Niche Blooms — แอป Android ใบเสร็จ + PromptPay QR

แอป Android สำหรับจัดการบิล/งวดผ่อน **ในเครื่องเท่านั้น** — แก้ชื่อลูกค้า, งวด, ยอดเงิน,
วันที่ ได้ในแอป แล้ว QR PromptPay (ฝังยอดชำระ) regenerate ให้ทันที ไม่ต้องแก้ไฟล์
หลังบ้านหรือรอ deploy

## เปิดโปรเจกต์

1. เปิด Android Studio (Ladybug ขึ้นไป) → `File > Open` → เลือกโฟลเดอร์ `android/`
2. Android Studio จะ sync Gradle ตาม `gradle/wrapper/gradle-wrapper.properties`
   (Gradle 8.9, AGP 8.7.3, Kotlin 2.0.21, JDK 17)
3. รันบน emulator หรือเครื่องจริง (minSdk 26 = Android 8.0+)

## โครงสร้าง

| ไฟล์ | หน้าที่ |
| --- | --- |
| `app/src/main/java/.../promptpay/PromptPayEngine.kt` | ตัวสร้าง payload QR PromptPay (EMVCo/BOT) — port จาก `promptpay.py` ที่รากของ repo ให้ sync กันไว้ |
| `app/src/main/java/.../data/db/` | Room DB — ลูกค้า / สัญญา / งวด / ตั้งค่า (เก็บในเครื่อง) |
| `app/src/main/java/.../data/BillingRepository.kt` | CRUD + import/export `billing_data.json` (รูปแบบเดียวกับสคริปต์ Python) |
| `app/src/main/java/.../ui/` | หน้าจอ Compose — รายชื่อ, รายละเอียด+แก้งวด, ใบเสร็จ+QR, ตั้งค่า |
| `app/src/main/java/.../pdf/ReceiptPdfWriter.kt` | สร้าง PDF A5 + แชร์เข้า LINE ผ่าน share sheet |
| `app/src/test/java/.../PromptPayEngineTest.kt` | Unit test ของ engine — เวกเตอร์เดียวกับ `tests/test_promptpay.py` |

## หลักการทำงาน

- **ยอดค้างชำระ = ผลรวมงวดที่ยังไม่จ่าย** คำนวณสดจาก DB ทุกครั้ง ไม่มี cache จึงไม่มีปัญหายอดผิด
- **QR คือผลลัพธ์ reactive** ของ (ยอดค้างชำระ + เลขพร้อมเพย์ + ข้อมูลร้าน) — แก้อะไร QR เปลี่ยนทันที
- ข้อมูลทั้งหมดอยู่ใน SQLite ในเครื่อง ออกแบบตามแนวคิด privacy ของ repo (ไม่มี server)
- สำรองข้อมูล: หน้าตั้งค่า → "ส่งออก JSON" ได้ไฟล์ `billing_data.json`; "นำเข้า JSON" อ่านไฟล์เดิมจากสคริปต์ Python ได้ทันที

## ทดสอบ

```bash
./gradlew testDebugUnitTest
```

Unit test ครอบ CRC (known vector 0x29B1), TLV byte-length สำหรับภาษาไทย, sub-tag
01/02/03, การตัดข้อความแบบไบต์ และการปฏิเสธยอดติดลบ — เวกเตอร์ชุดเดียวกับ
`tests/test_promptpay.py` ฝั่ง Python

หมายเหตุ: sandbox ที่ใช้เขียนโปรเจกต์นี้ไม่มี Android SDK/Gradle จึงยังไม่ได้ build จริง —
เปิดครั้งแรกใน Android Studio แล้วรัน `testDebugUnitTest` เพื่อยืนยัน

## เช็คลิสต์ใช้งานจริงครั้งแรก

1. หน้าตั้งค่า → ใส่เลขพร้อมเพย์ (แอปตรวจ 10/13/15 หลักให้ก่อนบันทึก) และข้อมูลร้าน
2. นำเข้า `billing_data.json` เดิม (ถ้ามี) หรือเพิ่มลูกค้าเอง
3. เปิดหน้าลูกค้า → กดติ๊กงวดที่จ่ายแล้ว → เปิดหน้าใบเสร็จ (ไอคอนมุมขวาบน) → QR พร้อมยอดล่าสุด
4. กด "แชร์ PDF" หรือ "แชร์ QR" เพื่อส่งให้ลูกค้าทาง LINE
