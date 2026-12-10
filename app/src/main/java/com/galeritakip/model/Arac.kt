package com.galeritakip.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.galeritakip.data.Converters
import java.util.Date

@Entity(tableName = "araclar")
@TypeConverters(Converters::class)
data class Arac(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val marka: String,
    val model: String,
    val yil: Int,

    val aliciSatici: String, // Kimden alındı / Kime satıldı

    val alisTarihi: Date,
    val satisTarihi: Date? = null, // null = hala envanterde

    val alisFiyati: Double,
    val satisFiyati: Double? = null, // null = henüz satılmadı

    val fotoPath: String? = null, // Fotoğraf dosya yolu

    val notlar: String? = null, // Ek notlar
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
) {
    // Hesaplanmış alanlar
    val durum: Durum
        get() = if (satisTarihi == null) Durum.ENVANTERDE else Durum.SATILDI

    val karZarar: Double?
        get() = if (satisFiyati != null) satisFiyati!! - alisFiyati else null

    val karZararYuzde: Double?
        get() = if (satisFiyati != null && alisFiyati > 0) ((satisFiyati!! - alisFiyati) / alisFiyati * 100) else null
}

enum class Durum {
    ENVANTERDE, SATILDI
}