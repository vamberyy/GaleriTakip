package com.galeritakip.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.galeritakip.R
import com.galeritakip.data.AppDatabase
import com.galeritakip.ui.AracViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class IstatistikFragment : Fragment() {

    private var _binding: com.galeritakip.databinding.FragmentIstatistikBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AracViewModel by viewModels()

    private val numberFormat = NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
        maximumFractionDigits = 0
        currency = java.util.Currency.getInstance("TRY")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = com.galeritakip.databinding.FragmentIstatistikBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().title = "İstatistikler"
        loadIstatistikler()
    }

    private fun loadIstatistikler() {
        lifecycleScope.launch(Dispatchers.IO) {
            val db = AppDatabase.getDatabase(requireContext())
            val dao = db.aracDao()

            val envanterSayisi = dao.getEnvanterSayisi()
            val satilanSayisi = dao.getSatilanSayisi()
            val envanterToplamMaliyet = dao.getEnvanterToplamMaliyet() ?: 0.0
            val toplamKar = dao.getToplamKar() ?: 0.0
            val ortalamaKar = dao.getOrtalamaKar() ?: 0.0

            // Toplam Satış
            val toplamSatis = dao.getToplamSatis() ?: 0.0

            // ROI hesapla
            val roi = if (envanterToplamMaliyet > 0) {
                ((toplamSatis - envanterToplamMaliyet) / envanterToplamMaliyet) * 100
            } else 0.0

            requireActivity().runOnUiThread {
                updateUI(
                    envanterSayisi = envanterSayisi,
                    satilanSayisi = satilanSayisi,
                    envanterToplamMaliyet = envanterToplamMaliyet,
                    toplamSatis = toplamSatis,
                    toplamKar = toplamKar,
                    ortalamaKar = ortalamaKar,
                    roi = roi
                )
            }
        }
    }

    private fun updateUI(
        envanterSayisi: Int,
        satilanSayisi: Int,
        envanterToplamMaliyet: Double,
        toplamSatis: Double,
        toplamKar: Double,
        ortalamaKar: Double,
        roi: Double
    ) {
        // Genel Özet
        binding.tvEnvanterSayisi.text = envanterSayisi.toString()
        binding.tvSatilanSayisi.text = satilanSayisi.toString()
        binding.tvToplamMaliyet.text = numberFormat.format(envanterToplamMaliyet)

        // Kar/Zarar
        val karColor = if (toplamKar >= 0) requireContext().getColor(android.R.color.holo_green_dark)
        else requireContext().getColor(android.R.color.holo_red_dark)

        binding.tvToplamKar.text = numberFormat.format(toplamKar)
        binding.tvToplamKar.setTextColor(karColor)

        binding.tvOrtalamaKar.text = numberFormat.format(ortalamaKar)

        // Detaylı Tablo
        binding.tvDetayToplamAlis.text = numberFormat.format(envanterToplamMaliyet)
        binding.tvDetayToplamSatis.text = numberFormat.format(toplamSatis)

        val netKar = toplamSatis - envanterToplamMaliyet
        val netKarColor = if (netKar >= 0) requireContext().getColor(android.R.color.holo_green_dark)
        else requireContext().getColor(android.R.color.holo_red_dark)

        binding.tvDetayNetKar.text = numberFormat.format(netKar)
        binding.tvDetayNetKar.setTextColor(netKarColor)

        binding.tvDetayROI.text = String.format(Locale.getDefault(), "%%.1f%%", roi)
        binding.tvDetayROI.setTextColor(if (roi >= 0) requireContext().getColor(android.R.color.holo_green_dark)
        else requireContext().getColor(android.R.color.holo_red_dark))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}