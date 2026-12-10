package com.galeritakip.data

import androidx.room.*
import com.galeritakip.model.Arac
import com.galeritakip.model.Durum
import kotlinx.coroutines.flow.Flow

@Dao
interface AracDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(arac: Arac): Long

    @Update
    suspend fun update(arac: Arac): Int

    @Delete
    suspend fun delete(arac: Arac): Int

    @Query("DELETE FROM araclar WHERE id = :id")
    suspend fun deleteById(id: Long): Int

    // Tüm araçlar (yeni eklenenler üstte)
    @Query("SELECT * FROM araclar ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Arac>>

    // Sadece envanterdeki araçlar
    @Query("SELECT * FROM araclar WHERE satisTarihi IS NULL ORDER BY createdAt DESC")
    fun getEnvanterdeki(): Flow<List<Arac>>

    // Satılan araçlar
    @Query("SELECT * FROM araclar WHERE satisTarihi IS NOT NULL ORDER BY satisTarihi DESC")
    fun getSatilanlar(): Flow<List<Arac>>

    // ID ile getir
    @Query("SELECT * FROM araclar WHERE id = :id")
    fun getById(id: Long): Flow<Arac?>

    // Arama (marka, model, alıcı/satıcı)
    @Query("SELECT * FROM araclar WHERE marka LIKE :query OR model LIKE :query OR aliciSatici LIKE :query ORDER BY createdAt DESC")
    fun search(query: String): Flow<List<Arac>>

    // İstatistikler
    @Query("SELECT COUNT(*) FROM araclar WHERE satisTarihi IS NULL")
    suspend fun getEnvanterSayisi(): Int

    @Query("SELECT COUNT(*) FROM araclar WHERE satisTarihi IS NOT NULL")
    suspend fun getSatilanSayisi(): Int

    @Query("SELECT SUM(alisFiyati) FROM araclar WHERE satisTarihi IS NULL")
    suspend fun getEnvanterToplamMaliyet(): Double?

    @Query("SELECT SUM(satisFiyati - alisFiyati) FROM araclar WHERE satisTarihi IS NOT NULL")
    suspend fun getToplamKar(): Double?

    @Query("SELECT AVG(satisFiyati - alisFiyati) FROM araclar WHERE satisTarihi IS NOT NULL")
    suspend fun getOrtalamaKar(): Double?

    @Query("SELECT SUM(satisFiyati) FROM araclar WHERE satisTarihi IS NOT NULL")
    suspend fun getToplamSatis(): Double?
}