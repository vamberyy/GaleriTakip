package com.galeritakip.ui.fragments

import android.app.Activity
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.galeritakip.R
import com.galeritakip.data.AppDatabase
import com.galeritakip.model.Arac
import com.galeritakip.ui.AracViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FormFragment : Fragment() {

    private var _binding: com.galeritakip.databinding.FragmentFormBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AracViewModel by viewModels()

    private var selectedImageUri: Uri? = null
    private var savedImagePath: String? = null
    private var isEditing = false
    private var editingAracId: Long = -1

    private val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())

    // Activity Result Launchers
    private val pickImageLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            selectedImageUri = result.data?.data
            loadAndSaveImage()
        }
    }

    private val takePhotoLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            // Kamera ile çekilen fotoğraf savedImagePath'te zaten var
            updateImagePreview()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = com.galeritakip.databinding.FragmentFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Argümanları al
        val args = FormFragmentArgs.fromBundle(requireArguments())
        editingAracId = args.aracId
        isEditing = editingAracId != -1L

        // Toolbar title
        requireActivity().title = if (isEditing) getString(R.string.form_title_duzenle) else getString(R.string.form_title_yeni)

        setupUI()
        setupListeners()

        if (isEditing) {
            loadAracData()
        }
    }

    private fun setupUI() {
        // Hala envanterde checkbox
        binding.cbHalaEnvanterde.setOnCheckedChangeListener { _, isChecked ->
            binding.tilSatisTarihi.visibility = if (isChecked) View.GONE else View.VISIBLE
            binding.tilSatisFiyati.visibility = if (isChecked) View.GONE else View.VISIBLE
            if (isChecked) {
                binding.etSatisTarihi.text?.clear()
                binding.etSatisFiyati.text?.clear()
            }
        }

        // Tarih seçiciler
        binding.etAlisTarihi.setOnClickListener { showDatePicker(binding.etAlisTarihi) }
        binding.etSatisTarihi.setOnClickListener { showDatePicker(binding.etSatisTarihi) }

        // Clear icon listener for dates
        binding.tilAlisTarihi.setEndIconOnClickListener { binding.etAlisTarihi.text?.clear() }
        binding.tilSatisTarihi.setEndIconOnClickListener { binding.etSatisTarihi.text?.clear() }
    }

    private fun setupListeners() {
        // Fotoğraf seç
        binding.btnFotoSec.setOnClickListener { showImagePickerDialog() }

        // Fotoğraf sil
        binding.btnFotoSil.setOnClickListener {
            selectedImageUri = null
            savedImagePath = null
            updateImagePreview()
        }

        // Kaydet
        binding.btnKaydet.setOnClickListener { saveArac() }

        // İptal
        binding.btnIptal.setOnClickListener { findNavController().navigateUp() }
    }

    private fun loadAracData() {
        viewModel.getById(editingAracId).observe(viewLifecycleOwner) { arac ->
            arac?.let { fillForm(it) }
        }
    }

    private fun fillForm(arac: Arac) {
        binding.etMarka.setText(arac.marka)
        binding.etModel.setText(arac.model)
        binding.etYil.setText(arac.yil.toString())
        binding.etAliciSatici.setText(arac.aliciSatici)
        binding.etAlisTarihi.setText(dateFormat.format(arac.alisTarihi))
        binding.etAlisFiyati.setText(String.format(Locale.getDefault(), "%.2f", arac.alisFiyati))
        binding.etNotlar.setText(arac.notlar ?: "")

        // Satış bilgileri
        if (arac.satisTarihi != null && arac.satisFiyati != null) {
            binding.cbHalaEnvanterde.isChecked = false
            binding.etSatisTarihi.setText(dateFormat.format(arac.satisTarihi!!))
            binding.etSatisFiyati.setText(String.format(Locale.getDefault(), "%.2f", arac.satisFiyati!!))
        } else {
            binding.cbHalaEnvanterde.isChecked = true
        }

        // Fotoğraf
        arac.fotoPath?.let { path ->
            savedImagePath = path
            updateImagePreview()
        }
    }

    private fun showDatePicker(editText: com.google.android.material.textfield.TextInputEditText) {
        val calendar = java.util.Calendar.getInstance()
        val currentText = editText.text.toString()
        if (currentText.isNotEmpty()) {
            try {
                calendar.time = dateFormat.parse(currentText)
            } catch (e: Exception) {
                // Use current date
            }
        }

        com.google.android.material.datepicker.MaterialDatePicker.Builder.datePicker()
            .setSelection(calendar.timeInMillis)
            .setTitleText(if (editText == binding.etAlisTarihi) "Alış Tarihi Seçin" else "Satış Tarihi Seçin")
            .build()
            .also { picker ->
                picker.addOnPositiveButtonClickListener { selection ->
                    calendar.timeInMillis = selection
                    editText.setText(dateFormat.format(calendar.time))
                }
                picker.show(requireActivity().supportFragmentManager, "DATE_PICKER")
            }
    }

    private fun showImagePickerDialog() {
        val options = arrayOf("Galeriden Seç", "Kamera ile Çek")
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Fotoğraf Ekle")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> pickFromGallery()
                    1 -> takePhoto()
                }
            }
            .show()
    }

    private fun pickFromGallery() {
        val intent = Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        intent.type = "image/*"
        pickImageLauncher.launch(intent)
    }

    private fun takePhoto() {
        val file = createImageFile()
        savedImagePath = file.absolutePath
        val uri = androidx.core.content.FileProvider.getUriForFile(
            requireContext(),
            "${requireContext().packageName}.fileprovider",
            file
        )
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        intent.putExtra(MediaStore.EXTRA_OUTPUT, uri)
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        takePhotoLauncher.launch(intent)
    }

    private fun createImageFile(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = requireContext().getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES)
        return File.createTempFile("IMG_${timeStamp}_", ".jpg", storageDir!!)
    }

    private fun loadAndSaveImage() {
        selectedImageUri?.let { uri ->
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val inputStream = requireContext().contentResolver.openInputStream(uri)
                    val file = createImageFile()
                    val outputStream = FileOutputStream(file)
                    inputStream?.copyTo(outputStream)
                    inputStream?.close()
                    outputStream.close()
                    savedImagePath = file.absolutePath
                    requireActivity().runOnUiThread { updateImagePreview() }
                } catch (e: Exception) {
                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "Fotoğraf kaydedilemedi: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun updateImagePreview() {
        if (savedImagePath != null && savedImagePath!!.isNotEmpty()) {
            Glide.with(this)
                .load(File(savedImagePath!!))
                .centerCrop()
                .placeholder(R.drawable.bg_foto_placeholder)
                .into(binding.ivFoto)
            binding.btnFotoSil.visibility = View.VISIBLE
        } else {
            binding.ivFoto.setImageResource(R.drawable.bg_foto_placeholder)
            binding.btnFotoSil.visibility = View.GONE
        }
    }

    private fun saveArac() {
        // Validasyon
        val marka = binding.etMarka.text.toString().trim()
        val model = binding.etModel.text.toString().trim()
        val yilStr = binding.etYil.text.toString().trim()
        val aliciSatici = binding.etAliciSatici.text.toString().trim()
        val alisTarihiStr = binding.etAlisTarihi.text.toString().trim()
        val alisFiyatiStr = binding.etAlisFiyati.text.toString().trim()

        if (TextUtils.isEmpty(marka) || TextUtils.isEmpty(model) || TextUtils.isEmpty(yilStr)
            || TextUtils.isEmpty(aliciSatici) || TextUtils.isEmpty(alisTarihiStr)
            || TextUtils.isEmpty(alisFiyatiStr)) {
            Toast.makeText(requireContext(), R.string.msg_alanlari_doldurun, Toast.LENGTH_SHORT).show()
            return
        }

        val yil = yilStr.toIntOrNull() ?: return
        val alisFiyati = alisFiyatiStr.toDoubleOrNull() ?: return

        var alisTarihi: Date
        try {
            alisTarihi = dateFormat.parse(alisTarihiStr)!!
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Geçersiz alış tarihi", Toast.LENGTH_SHORT).show()
            return
        }

        // Satış bilgileri
        var satisTarihi: Date? = null
        var satisFiyati: Double? = null

        if (!binding.cbHalaEnvanterde.isChecked) {
            val satisTarihiStr = binding.etSatisTarihi.text.toString().trim()
            val satisFiyatiStr = binding.etSatisFiyati.text.toString().trim()

            if (TextUtils.isEmpty(satisTarihiStr) || TextUtils.isEmpty(satisFiyatiStr)) {
                Toast.makeText(requireContext(), "Satış tarihi ve fiyatı girin", Toast.LENGTH_SHORT).show()
                return
            }

            try {
                satisTarihi = dateFormat.parse(satisTarihiStr)
                satisFiyati = satisFiyatiStr.toDoubleOrNull()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Geçersiz satış tarihi/fiyatı", Toast.LENGTH_SHORT).show()
                return
            }
        }

        val notlar = binding.etNotlar.text.toString().trim().takeIf { it.isNotEmpty() }

        val arac = Arac(
            id = if (isEditing) editingAracId else 0,
            marka = marka,
            model = model,
            yil = yil,
            aliciSatici = aliciSatici,
            alisTarihi = alisTarihi,
            satisTarihi = satisTarihi,
            alisFiyati = alisFiyati,
            satisFiyati = satisFiyati,
            fotoPath = savedImagePath,
            notlar = notlar,
            updatedAt = Date()
        )

        if (isEditing) {
            viewModel.update(arac)
            Toast.makeText(requireContext(), R.string.msg_guncellendi, Toast.LENGTH_SHORT).show()
        } else {
            viewModel.insert(arac)
            Toast.makeText(requireContext(), R.string.msg_kaydedildi, Toast.LENGTH_SHORT).show()
        }

        findNavController().navigateUp()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}