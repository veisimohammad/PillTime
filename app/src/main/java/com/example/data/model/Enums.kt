package com.example.data.model

enum class MedicineForm(val persianTitle: String, val defaultUnit: String) {
    PILL("قرص", "عدد"),
    CAPSULE("کپسول", "عدد"),
    SYRUP("شربت", "میلی‌لیتر"),
    INJECTION("آمپول / تزریق", "دوز"),
    DROPS("قطره", "قطره"),
    SPRAY("اسپری", "پاف"),
    OINTMENT("پماد / کرم", "مرتبه"),
    POWDER("پودر / ساشه", "ساشه"),
    SUPPOSITORY("شیاف", "عدد"),
    OTHER("سایر", "عدد"),
}

enum class ScheduleType(val persianTitle: String, val description: String) {
    DAILY_TIMES("روزانه در ساعت‌های مشخص", "مثلاً ساعت ۰۸:۰۰ و ۲۰:۰۰ هر روز"),
    INTERVAL_HOURS("هر چند ساعت یک‌بار", "مثلاً هر ۶، ۸ یا ۱۲ ساعت"),
    SELECTED_WEEKDAYS("روزهای منتخب هفته", "انتخاب روزهای خاص مثل شنبه و سه‌شنبه"),
    MONTHLY("ماهانه (تاریخ شمسی)", "روزهای مشخص در هر ماه شمسی"),
}

enum class AlertMode(val persianTitle: String, val description: String) {
    NOTIFICATION("اعلان ساده", "نوتیفیکیشن با صدا و دکمه‌های سریع"),
    FULL_SCREEN_ALARM("آلارم تمام‌صفحه", "نمایش روی صفحه قفل با زنگ پیوسته"),
}

enum class SoundType(val persianTitle: String) {
    DEFAULT_ALARM("زنگ هشدار پیش‌فرض"),
    DEFAULT_NOTIFICATION("صدای اعلان پیش‌فرض"),
    SYSTEM_RINGTONE("زنگ سیستم گوشی"),
    CUSTOM_FILE("فایل صوتی دلخواه"),
}

enum class DoseStatus(val persianTitle: String) {
    TAKEN("مصرف شد"),
    SKIPPED("رد شد"),
    SNOOZED("به تعویق افتاد"),
    MISSED("فراموش شد"),
}

enum class TimelineStatus(val persianTitle: String) {
    TAKEN("مصرف شد"),
    SKIPPED("رد شد"),
    SNOOZED("در انتظار مجدد"),
    DUE("سررسید مصرف"),
    UPCOMING("در پیش رو"),
    MISSED("فراموش شد"),
}
