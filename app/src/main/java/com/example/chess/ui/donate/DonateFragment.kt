package com.example.chess.ui.donate

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContentValues
import android.content.res.Resources
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.chess.R
import com.example.chess.ui.common.setSingleClickListener
import com.example.chess.utils.FirebaseTracker
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DonateFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_donate, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val addressText = view.findViewById<TextView>(R.id.donateAddressText)
        addressText.setText(R.string.donate_address_value)
        val copyAddressClick = View.OnClickListener {
            copyDonationAddress(addressText.text.toString())
        }

        view.findViewById<View>(R.id.donateBackButton).setSingleClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.donateAddressContainer).setSingleClickListener { clickedView ->
            copyAddressClick.onClick(clickedView)
        }
        view.findViewById<View>(R.id.btnCopybank).setSingleClickListener { clickedView ->
            copyAddressClick.onClick(clickedView)
        }
        view.findViewById<View>(R.id.donateNowButton).setSingleClickListener { clickedView ->
            copyAddressClick.onClick(clickedView)
        }
        view.findViewById<View>(R.id.donateQrImage).setSingleClickListener {
            showQrPreviewDialog()
        }
    }

    private fun copyDonationAddress(address: String) {
        val clipboard = requireContext()
            .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val label = getString(R.string.donate_account_address)

        clipboard.setPrimaryClip(ClipData.newPlainText(label, address))
        FirebaseTracker.logButtonClick("donate_copy_address")
        Toast.makeText(requireContext(), R.string.donate_address_copied, Toast.LENGTH_SHORT).show()
    }

    private fun showQrPreviewDialog() {
        FirebaseTracker.logButtonClick("donate_qr_preview")
        val context = requireContext()
        val dialog = Dialog(context)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val content = layoutInflater.inflate(R.layout.dialog_donate_qr, null)
        content.findViewById<View>(R.id.qrDialogCloseButton).setSingleClickListener {
            dialog.dismiss()
        }
        content.findViewById<View>(R.id.qrDialogDownloadButton).setSingleClickListener {
            saveQrToDownloads()
        }

        dialog.setContentView(content)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(
                (resources.displayMetrics.widthPixels * 0.9f).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    private fun saveQrToDownloads() {
        val appContext = context?.applicationContext ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                saveQrToDownloadsInternal(appContext)
            }
            Toast.makeText(
                appContext,
                if (saved) R.string.donate_qr_saved else R.string.donate_qr_save_failed,
                Toast.LENGTH_SHORT
            ).show()
            FirebaseTracker.logButtonClick(if (saved) "donate_qr_download_success" else "donate_qr_download_failed")
        }
    }

    private fun saveQrToDownloadsInternal(context: Context): Boolean {
        val resolver = context.contentResolver
        val fileName = "chess_donation_qr_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Download/Chess")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
            return false
        }

        try {
            resolver.openOutputStream(uri)?.use { output ->
                val qrBitmap = createHighResolutionQrBitmap(context.resources)
                try {
                    qrBitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                } finally {
                    qrBitmap.recycle()
                }
            } ?: throw IOException("Unable to open QR output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            return true
        } catch (exception: Exception) {
            resolver.delete(uri, null, null)
            FirebaseTracker.recordNonFatal(exception, "save_donation_qr")
            return false
        }
    }

    private fun createHighResolutionQrBitmap(resources: Resources): Bitmap {
        val source = BitmapFactory.decodeResource(resources, R.drawable.qr)
        val targetSize = 2048
        val maxSide = maxOf(source.width, source.height)

        return if (maxSide >= targetSize) {
            source
        } else {
            val scale = targetSize.toFloat() / maxSide.toFloat()
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).toInt(),
                (source.height * scale).toInt(),
                false
            )
        }
    }
}
