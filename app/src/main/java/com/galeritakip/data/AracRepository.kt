package com.galeritakip.data

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import com.galeritakip.model.Arac
import com.galeritakip.model.Durum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class AracRepository(private val dao: AracDao) {

    // Flow -> LiveData dönüşümü (UI için)
    val allAraclar: LiveData<List<Arac>> = dao.getAll().asLiveData(Dispatchers.IO)
    val envanterdekiAraclar: LiveData<List<Arac>> = dao.getEnvanterdeki().asLiveData(Dispatchers.IO)
    val satilanAraclar: LiveData<List<Arac>> = dao.getSatilanlar().asLiveData(Dispatchers.IO)

    suspend fun insert(arac: Arac) = dao.insert(arac)

    suspend fun update(arac: Arac) = dao.update(arac)

    suspend fun delete(arac: Arac) = dao.delete(arac)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    fun getById(id: Long): LiveData<Arac?> = dao.getById(id).asLiveData(Dispatchers.IO)

    fun search(query: String): LiveData<List<Arac>> = dao.search("%$query%").asLiveData(Dispatchers.IO)

    // İstatistikler
    suspend fun getEnvanterSayisi(): Int = dao.getEnvanterSayisi()
    suspend fun getSatilanSayisi(): Int = dao.getSatilanSayisi()
    suspend fun getEnvanterToplamMaliyet(): Double? = dao.getEnvanterToplamMaliyet()
    suspend fun getToplamKar(): Double? = dao.getToplamKar()
    suspend fun getOrtalamaKar(): Double? = dao.getOrtalamaKar()
}