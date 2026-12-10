package com.galeritakip.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.map
import com.galeritakip.data.AracRepository
import com.galeritakip.data.AppDatabase
import com.galeritakip.model.Arac
import com.galeritakip.model.Durum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AracViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AracRepository = AracRepository(AppDatabase.getDatabase(application).aracDao())

    // UI State
    val allAraclar: LiveData<List<Arac>> = repository.allAraclar
    val envanterdekiAraclar: LiveData<List<Arac>> = repository.envanterdekiAraclar
    val satilanAraclar: LiveData<List<Arac>> = repository.satilanAraclar

    // Filtreleme için
    private val _filter = MutableLiveData<String>("")
    val filter: LiveData<String> = _filter

    // Arama sonuçları
    val searchResults: LiveData<List<Arac>> = _filter.map { query ->
        // Bu aslında repository.search kullanmalı ama LiveData transformation ile yapıyoruz
        // Gerçek implementasyon için MediatorLiveData veya switchMap kullanılmalı
        emptyList()
    }.distinctUntilChanged()

    // İstatistikler
    private val _istatistikler = MutableLiveData<Istatistikler>()
    val istatistikler: LiveData<Istatistikler> = _istatistikler

    data class Istatistikler(
        val envanterSayisi: Int = 0,
        val satilanSayisi: Int = 0,
        val envanterToplamMaliyet: Double = 0.0,
        val toplamKar: Double = 0.0,
        val ortalamaKar: Double = 0.0
    )

    fun setFilter(query: String) {
        _filter.value = query
    }

    fun insert(arac: Arac) {
        launch(Dispatchers.IO) {
            repository.insert(arac)
        }
    }

    fun update(arac: Arac) {
        launch(Dispatchers.IO) {
            repository.update(arac)
        }
    }

    fun delete(arac: Arac) {
        launch(Dispatchers.IO) {
            repository.delete(arac)
        }
    }

    fun deleteById(id: Long) {
        launch(Dispatchers.IO) {
            repository.deleteById(id)
        }
    }

    fun getById(id: Long) = repository.getById(id)

    fun refreshIstatistikler() {
        launch(Dispatchers.IO) {
            val envanterSayisi = repository.getEnvanterSayisi()
            val satilanSayisi = repository.getSatilanSayisi()
            val envanterToplamMaliyet = repository.getEnvanterToplamMaliyet() ?: 0.0
            val toplamKar = repository.getToplamKar() ?: 0.0
            val ortalamaKar = repository.getOrtalamaKar() ?: 0.0

            _istatistikler.postValue(Istatistikler(
                envanterSayisi = envanterSayisi,
                satilanSayisi = satilanSayisi,
                envanterToplamMaliyet = envanterToplamMaliyet,
                toplamKar = toplamKar,
                ortalamaKar = ortalamaKar
            ))
        }
    }
}