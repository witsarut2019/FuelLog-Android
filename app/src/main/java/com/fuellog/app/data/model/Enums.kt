package com.fuellog.app.data.model

enum class FuelType(val thLabel: String, val enLabel: String) {
    GASOHOL_95("แก๊สโซฮอล์ 95", "Gasohol 95"),
    GASOHOL_91("แก๊สโซฮอล์ 91", "Gasohol 91"),
    E20("แก๊สโซฮอล์ E20", "Gasohol E20"),
    E85("แก๊สโซฮอล์ E85", "Gasohol E85"),
    BENZENE_95("เบนซิน 95", "Benzene 95"),
    DIESEL_B7("ดีเซล B7", "Diesel B7"),
    DIESEL_PREMIUM("ดีเซลพรีเมียม", "Premium Diesel"),
    LPG("แก๊ส LPG", "LPG"),
    NGV("แก๊ส NGV", "NGV"),
    HYBRID("ไฮบริด", "Hybrid"),
    EV("ไฟฟ้า (EV)", "Electric (EV)");

    val isElectric: Boolean get() = this == EV
}

enum class ExpenseCategory(val thLabel: String, val enLabel: String, val colorHex: Long) {
    MAINTENANCE("ซ่อมบำรุง / เช็กระยะ", "Maintenance / Service", 0xFF1565C0),
    INSURANCE("ประกันภัย / พ.ร.บ.", "Insurance", 0xFF6A1B9A),
    TAX_REGISTRATION("ภาษีรถ / ต่อทะเบียน", "Tax & Registration", 0xFF00838F),
    CAR_WASH("ล้างรถ / เคลือบสี", "Car Wash & Detailing", 0xFF0277BD),
    PARKING("ค่าจอดรถ", "Parking", 0xFF455A64),
    TOLL("ค่าทางด่วน", "Toll / Expressway", 0xFFEF6C00),
    TIRES_BATTERY("ยาง / แบตเตอรี่", "Tires & Battery", 0xFFC62828),
    ACCESSORIES("อุปกรณ์ตกแต่ง", "Accessories", 0xFF2E7D32),
    FINE("ค่าปรับจราจร", "Traffic Fine", 0xFFAD1457),
    OTHER("ค่าใช้จ่ายอื่นๆ", "Other", 0xFF5D4037)
}

enum class ReminderType(val thLabel: String, val enLabel: String, val colorHex: Long) {
    OIL_CHANGE("เปลี่ยนน้ำมันเครื่อง", "Oil Change", 0xFFEF6C00),
    SERVICE_CHECK("เช็กระยะศูนย์บริการ", "Scheduled Service", 0xFF1565C0),
    TAX_PRB("ต่อภาษี / พ.ร.บ.", "Tax & Compulsory Insurance (PRB)", 0xFF00838F),
    INSURANCE("ต่อประกันภัยรถยนต์", "Car Insurance Renewal", 0xFF6A1B9A),
    TIRES("สลับยาง / เปลี่ยนยาง", "Tire Rotation / Replacement", 0xFFC62828),
    BATTERY("ตรวจเช็กแบตเตอรี่", "Battery Check", 0xFF2E7D32),
    BRAKES("ตรวจเช็กผ้าเบรก", "Brake Inspection", 0xFFAD1457),
    OTHER("แจ้งเตือนอื่นๆ", "Other Reminder", 0xFF5D4037)
}
