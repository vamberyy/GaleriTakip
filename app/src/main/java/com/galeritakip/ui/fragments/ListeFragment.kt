package com.galeritakip.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.SearchView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.ui.setupWithNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.galeritakip.R
import com.galeritakip.data.AppDatabase
import com.galeritakip.model.Arac
import com.galeritakip.model.Durum
import com.galeritakip.ui.AracViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class ListeFragment : Fragment() {

    private var _binding: com.galeritakip.databinding.FragmentListeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AracViewModel by viewModels()

    private val adapter = AracAdapter()
    private var currentFilter: FilterType = FilterType.HEPSI

    private val numberFormat = NumberFormat.getCurrencyInstance(Locale.getDefault()).apply {
        maximumFractionDigits = 0
        currency = java.util.Currency.getInstance("TRY")
    }

    enum class FilterType { HEPSI, ENVANTER, SATILAN }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = com.galeritakip.databinding.FragmentListeBinding.inflate(inflater, container, false)
        setHasOptionsMenu(true)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupFilterChips()
        setupFAB()
        observeData()
    }

    private fun setupRecyclerView() {
        binding.rvAraclar.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAraclar.adapter = adapter
        adapter.setOnItemClickListener { arac ->
            val action = ListeFragmentDirections.actionListeToForm(arac.id)
            findNavController().navigate(action)
        }
        adapter.setOnItemLongClickListener { arac ->
            showDeleteDialog(arac)
            true
        }
    }

    private fun setupFilterChips() {
        binding.chipGroupFilter.setOnCheckedStateChangeListener { _, checkedIds ->
            currentFilter = when (checkedIds.firstOrNull()) {
                R.id.chipHepsi -> FilterType.HEPSI
                R.id.chipEnvanter -> FilterType.ENVANTER
                R.id.chipSatilan -> FilterType.SATILAN
                else -> FilterType.HEPSI
            }
            applyFilter()
        }
    }

    private fun setupFAB() {
        binding.fabEkle.setOnClickListener {
            val action = ListeFragmentDirections.actionListeToForm(-1)
            findNavController().navigate(action)
        }
    }

    private fun observeData() {
        // Tüm verileri gözle ve filtrele
        viewModel.allAraclar.observe(viewLifecycleOwner) { list ->
            adapter.submitList(list)
            updateEmptyState(list)
        }

        viewModel.istatistikler.observe(viewLifecycleOwner) { stats ->
            // İstatistikler fragment'ında kullanılıyor
        }
    }

    private fun applyFilter() {
        // Adapter'ın submitList zaten tüm veriyi alıyor, filter yapıyoruz
        // Gerçek implementasyonda ViewModel'de filter uygulanmalı
        // Şimdilik basitçe: allAraclar'dan filtreleyip adapter'a veriyoruz
        viewModel.allAraclar.observe(viewLifecycleOwner) { list ->
            val filtered = when (currentFilter) {
                FilterType.HEPSI -> list
                FilterType.ENVANTER -> list.filter { it.durum == Durum.ENVANTERDE }
                FilterType.SATILAN -> list.filter { it.durum == Durum.SATILDI }
            }
            adapter.submitList(filtered)
            updateEmptyState(filtered)
        }
    }

    private fun updateEmptyState(list: List<Arac>) {
        binding.llEmptyState.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        binding.rvAraclar.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun showDeleteDialog(arac: Arac) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Aracı Sil")
            .setMessage(getString(R.string.msg_sil_emin_misiniz))
            .setPositiveButton(R.string.evet) { _, _ ->
                viewModel.deleteById(arac.id)
                Toast.makeText(requireContext(), R.string.msg_silindi, Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(R.string.hayir, null)
            .show()
    }

    // SearchView
    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.menu_liste, menu)
        val searchItem = menu.findItem(R.id.action_search)
        val searchView = searchItem.actionView as SearchView
        searchView.setQueryHint(getString(R.string.arama_hint))
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String): Boolean {
                searchView.clearFocus()
                return true
            }

            override fun onQueryTextChange(newText: String): Boolean {
                // Basit filtreleme - ViewModel'de search kullanılmalı
                val filtered = adapter.currentList.filter { arac ->
                    arac.marka.contains(newText, ignoreCase = true) ||
                    arac.model.contains(newText, ignoreCase = true) ||
                    arac.aliciSatici.contains(newText, ignoreCase = true)
                }
                adapter.submitList(filtered)
                return true
            }
        })
        super.onCreateOptionsMenu(menu, inflater)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_istatistik -> {
                findNavController().navigate(ListeFragmentDirections.actionListeToIstatistik())
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // Adapter
    inner class AracAdapter : androidx.recyclerview.widget.ListAdapter<Arac, AracAdapter.AracViewHolder>(
        AracDiffCallback()
    ) {

        private var onItemClickListener: ((Arac) -> Unit)? = null
        private var onItemLongClickListener: ((Arac) -> Boolean)? = null

        fun setOnItemClickListener(listener: (Arac) -> Unit) {
            onItemClickListener = listener
        }

        fun setOnItemLongClickListener(listener: (Arac) -> Boolean) {
            onItemLongClickListener = listener
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AracViewHolder {
            val binding = com.galeritakip.databinding.ItemAracBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
            return AracViewHolder(binding)
        }

        override fun onBindViewHolder(holder: AracViewHolder, position: Int) {
            val arac = getItem(position)
            holder.bind(arac)
        }

        inner class AracViewHolder(private val binding: com.galeritakip.databinding.ItemAracBinding) :
            androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root) {

            fun bind(arac: Arac) {
                // Fotoğraf
                if (arac.fotoPath != null && arac.fotoPath!!.isNotEmpty()) {
                    Glide.with(itemView.context)
                        .load(java.io.File(arac.fotoPath!!))
                        .centerCrop()
                        .placeholder(R.drawable.bg_foto_placeholder)
                        .into(binding.ivFoto)
                } else {
                    binding.ivFoto.setImageResource(R.drawable.ic_car_placeholder)
                }

                // Marka Model
                binding.tvMarkaModel.text = "${arac.marka} ${arac.model}"

                // Yıl
                binding.tvYil.text = arac.yil.toString()

                // Alıcı/Satıcı
                binding.tvAliciSatici.text = arac.aliciSatici

                // Durum
                when (arac.durum) {
                    Durum.ENVANTERDE -> {
                        binding.tvDurum.text = getString(R.string.filtre_envanter)
                        binding.tvDurum.setBackgroundResource(R.drawable.bg_durum_envanter)
                    }
                    Durum.SATILDI -> {
                        binding.tvDurum.text = getString(R.string.filtre_satilan)
                        binding.tvDurum.setBackgroundResource(R.drawable.bg_durum_satildi)
                    }
                }

                // Fiyatlar
                binding.tvAlisFiyati.text = numberFormat.format(arac.alisFiyati)

                if (arac.satisFiyati != null) {
                    binding.tvSatisLabel.text = "Satış"
                    binding.tvSatisFiyati.text = numberFormat.format(arac.satisFiyati!!)
                    binding.tvSatisFiyati.setTextColor(
                        itemView.context.getColor(android.R.color.holo_blue_dark)
                    )
                } else {
                    binding.tvSatisLabel.text = "-"
                    binding.tvSatisFiyati.text = "-"
                    binding.tvSatisFiyati.setTextColor(
                        itemView.context.getColor(android.R.color.darker_gray)
                    )
                }

                // Kar/Zarar
                arac.karZarar?.let { kar ->
                    val yuzde = arac.karZararYuzde ?: 0.0
                    val prefix = if (kar >= 0) "+" else ""
                    binding.tvKarZarar.text = "${prefix}${numberFormat.format(kar)} (${prefix}${String.format("%.1f", yuzde)}%)"
                    binding.tvKarZarar.setTextColor(
                        if (kar >= 0) itemView.context.getColor(android.R.color.holo_green_dark)
                        else itemView.context.getColor(android.R.color.holo_red_dark)
                    )
                } ?: run {
                    binding.tvKarZarar.text = "-"
                    binding.tvKarZarar.setTextColor(itemView.context.getColor(android.R.color.darker_gray))
                }

                // Click listeners
                binding.root.setOnClickListener { onItemClickListener?.invoke(arac) }
                binding.root.setOnLongClickListener { onItemLongClickListener?.invoke(arac) ?: false }
            }
        }
    }

    class AracDiffCallback : androidx.recyclerview.widget.DiffUtil.ItemCallback<Arac>() {
        override fun areItemsTheSame(oldItem: Arac, newItem: Arac): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Arac, newItem: Arac): Boolean {
            return oldItem == newItem
        }
    }
}