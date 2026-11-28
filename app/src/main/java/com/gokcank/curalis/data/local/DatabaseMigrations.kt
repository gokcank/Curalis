package com.gokcank.curalis.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * CuralisDatabase için gerçek migration tanımları. fallbackToDestructiveMigration()
 * kasıtlı olarak kullanılmıyor (bkz. DatabaseModule) — her yeni sürüm burada elle
 * tanımlanmalı ki kullanıcı verisi güncellemelerde kaybolmasın.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // "Doğrulanmış kaynak / kullanıcı girişi" ayrımı için yeni sütun (bkz. Medication.isVerifiedSource).
        db.execSQL("ALTER TABLE medications ADD COLUMN isVerifiedSource INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Stok geçmişi (bkz. StockHistoryEntry) — daha önce stok her değişimde üzerine
        // yazılıyor, hiçbir kayıt tutulmuyordu.
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS stock_history (
                id TEXT NOT NULL PRIMARY KEY,
                medicationId TEXT NOT NULL,
                previousStock INTEGER,
                newStock INTEGER,
                reason TEXT NOT NULL,
                timestamp INTEGER NOT NULL
            )
            """
        )
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // İlaç atlama sebebi (bkz. SkipReason) — daha önce yalnızca durum tutuluyordu, sebep hiç kaydedilmiyordu.
        db.execSQL("ALTER TABLE reminders ADD COLUMN skipReason TEXT")
    }
}

val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // İlaç silinirken geçmiş doz kayıtlarının korunabilmesi için "arşivle" seçeneği
        // eklendi — arşivlenen ilaç satırı gerçekten silinmez, yalnızca aktif listelerden
        // gizlenir (bkz. Medication.isArchived).
        db.execSQL("ALTER TABLE medications ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // İlaç fotoğrafı — cihazda saklanan bir dosyanın yolu (bkz. MedicationPhotoStorage).
        // Sunucuya hiç yüklenmiyor.
        db.execSQL("ALTER TABLE medications ADD COLUMN photoPath TEXT")
    }
}

val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Doktor–ilaç bağlantısı: bir ilacı isteğe bağlı olarak bir doktora bağlar
        // (bkz. AddEditMedicationScreen'deki doktor seçici ve AddEditDoctorScreen'deki
        // "bu doktora bağlı ilaçlar" listesi).
        db.execSQL("ALTER TABLE medications ADD COLUMN doctorId TEXT")
    }
}

val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Randevu geçtikten sonra "gidildi mi" işareti + kısa bir ziyaret notu
        // (bkz. AddEditAppointmentScreen'deki "Ziyaret Bilgisi" bölümü).
        db.execSQL("ALTER TABLE appointments ADD COLUMN isVisited INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE appointments ADD COLUMN visitNote TEXT")
    }
}

val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Doz zaman damgası: kullanıcının bir dozu gerçekte ne zaman aldığını belirtebilmesi
        // (Şimdi / Tam zamanında / elle seçilen bir saat) için (bkz. DoseTakenTimeDialog).
        db.execSQL("ALTER TABLE reminders ADD COLUMN takenAtMillis INTEGER")
    }
}

val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Askıya Alma: arşivden farklı, geçici duraklatma (bkz. Medication.isSuspended).
        db.execSQL("ALTER TABLE medications ADD COLUMN isSuspended INTEGER NOT NULL DEFAULT 0")
        // Tedavi süresi (gün) — kutunun son kullanma tarihinden ayrı, yalnızca
        // bilgilendirme amaçlı bir alan (bkz. Medication.treatmentDurationDays).
        db.execSQL("ALTER TABLE medications ADD COLUMN treatmentDurationDays INTEGER")
    }
}

val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Reçete (Rx) numarası — eczaneden yenileme talep ederken referans olarak kullanılır.
        db.execSQL("ALTER TABLE medications ADD COLUMN rxNumber TEXT")
    }
}

val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Acil Durum Kişisi — Doktor'dan ayrı, basit bir kişi türü (bkz. EmergencyContact).
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS emergency_contacts (
                id TEXT NOT NULL PRIMARY KEY,
                name TEXT NOT NULL,
                relationship TEXT,
                phoneNumber TEXT,
                notes TEXT
            )
            """
        )
        // Bir randevu, Doktor'un alternatifi olarak bir Acil Durum Kişisi'ne atanabilir.
        db.execSQL("ALTER TABLE appointments ADD COLUMN emergencyContactId TEXT REFERENCES emergency_contacts(id) ON DELETE SET NULL")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_appointments_emergencyContactId ON appointments(emergencyContactId)")
    }
}

val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Döngüsel şemada dinlenme günlerinde de plasebo hap hatırlatması gösterilsin mi
        // (bkz. Medication.hasPlaceboDays / Reminder.isPlacebo).
        db.execSQL("ALTER TABLE medications ADD COLUMN hasPlaceboDays INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE reminders ADD COLUMN isPlacebo INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_19_20 = object : Migration(19, 20) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Semptom takibi — öznel şiddet (0-10) kayıtları, Vital'dan (nesnel ölçüm) ayrı
        // bir tablo olarak tutulur (bkz. Symptom).
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS symptoms (
                id TEXT NOT NULL PRIMARY KEY,
                type TEXT NOT NULL,
                severity INTEGER NOT NULL,
                timeInMillis INTEGER NOT NULL,
                notes TEXT
            )
            """
        )
    }
}

val MIGRATION_20_21 = object : Migration(20, 21) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Ölçüm başına hatırlatma — her VitalType için isteğe bağlı, bağımsız bir
        // "bunu ölçmeyi unutma" hatırlatıcısı (bkz. VitalReminderSetting).
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS vital_reminders (
                type TEXT NOT NULL PRIMARY KEY,
                enabled INTEGER NOT NULL,
                hour INTEGER NOT NULL,
                minute INTEGER NOT NULL,
                daysOfWeek TEXT NOT NULL
            )
            """
        )
    }
}

val MIGRATION_21_22 = object : Migration(21, 22) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Günlük Notları — serbest metinli, günde bir kayıt sağlık günlüğü (bkz. DailyNote).
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS daily_notes (
                dateMillis INTEGER NOT NULL PRIMARY KEY,
                content TEXT NOT NULL,
                mood TEXT
            )
            """
        )
    }
}

val MIGRATION_22_23 = object : Migration(22, 23) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // "Yarından itibaren" saat değişikliklerinde yeni saatlerin geçerli olduğu an
        // (bkz. Medication.timesEffectiveFrom).
        db.execSQL("ALTER TABLE medications ADD COLUMN timesEffectiveFrom INTEGER")
    }
}

val MIGRATION_23_24 = object : Migration(23, 24) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Tek dozun yeniden planlandığı zaman (bkz. Reminder.rescheduledToMillis).
        db.execSQL("ALTER TABLE reminders ADD COLUMN rescheduledToMillis INTEGER")
    }
}

val MIGRATION_24_25 = object : Migration(24, 25) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Askı ve arşiv dönemleri (ADR-014).
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS medication_pauses (
                id TEXT NOT NULL,
                medicationId TEXT NOT NULL,
                reason TEXT NOT NULL,
                startMillis INTEGER NOT NULL,
                endMillis INTEGER,
                PRIMARY KEY(id)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_medication_pauses_medicationId ON medication_pauses (medicationId)")
        // Zaten askıda ya da arşivde olan ilaçların gerçek başlangıcı bilinmez; dönem güncelleme anında açılır.
        for ((column, reason) in listOf("isSuspended" to "SUSPENDED", "isArchived" to "ARCHIVED")) {
            db.execSQL(
                """
                INSERT INTO medication_pauses (id, medicationId, reason, startMillis, endMillis)
                SELECT lower(hex(randomblob(16))), id, '$reason', CAST(strftime('%s','now') AS INTEGER) * 1000, NULL
                FROM medications WHERE $column = 1
                """.trimIndent()
            )
        }
    }
}

val MIGRATION_25_26 = object : Migration(25, 26) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Tedavi grupları (ADR-015).
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS treatment_groups (
                id TEXT NOT NULL,
                name TEXT NOT NULL,
                createdAt INTEGER NOT NULL,
                pausedSince INTEGER,
                plannedResumeMillis INTEGER,
                shiftOnAutoResume INTEGER NOT NULL,
                PRIMARY KEY(id)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS treatment_group_members (
                groupId TEXT NOT NULL,
                medicationId TEXT NOT NULL,
                PRIMARY KEY(groupId, medicationId)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS index_treatment_group_members_medicationId ON treatment_group_members (medicationId)")
        // İlacın kendi askısı ayrı tutulur; bugün askıda olanlar kendi askısıyla durmuş sayılır.
        db.execSQL("ALTER TABLE medications ADD COLUMN manuallySuspended INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE medications SET manuallySuspended = isSuspended")
        // Ara dönemlerine planlanan dönüş ve "kaldığı yerden" kayması.
        db.execSQL("ALTER TABLE medication_pauses ADD COLUMN plannedEndMillis INTEGER")
        db.execSQL("ALTER TABLE medication_pauses ADD COLUMN shiftDays INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE medication_pauses ADD COLUMN shiftOnAutoResume INTEGER NOT NULL DEFAULT 0")
    }
}

val CURALIS_MIGRATIONS = arrayOf(
    MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22,
    MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25, MIGRATION_25_26
)
