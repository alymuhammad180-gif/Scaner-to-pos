package com.kedailampung.floatscan

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Size
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

class QuickScanActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var overlayView: ScanOverlayView
    private lateinit var btnBarcode: Button
    private lateinit var btnQrCode: Button

    private val executor = Executors.newSingleThreadExecutor()
    private var scanner: BarcodeScanner? = null
    private var currentMode = ScanOverlayView.ScanMode.BARCODE
    private var scanned = false

    private val camPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startCamera()
        else {
            Toast.makeText(this, "Izin kamera diperlukan", Toast.LENGTH_SHORT).show()
            closeAndReturn()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FloatingScanService.setBubbleVisible(false)

        val root = FrameLayout(this)

        previewView = PreviewView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        overlayView = ScanOverlayView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scanMode = currentMode
        }

        val controlsWrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(32, 24, 32, 64)
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }

        val modeRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        btnBarcode = Button(this).apply {
            text = "Barcode"
            setTextColor(Color.WHITE)
            setOnClickListener { switchMode(ScanOverlayView.ScanMode.BARCODE) }
        }

        btnQrCode = Button(this).apply {
            text = "CodeQR"
            setTextColor(Color.WHITE)
            setOnClickListener { switchMode(ScanOverlayView.ScanMode.QR_CODE) }
        }

        val lpBtn = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            setMargins(12, 0, 12, 0)
        }
        modeRow.addView(btnBarcode, lpBtn)
        modeRow.addView(btnQrCode, lpBtn)

        val btnCancel = Button(this).apply {
            text = "Batal"
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = 24f
                setColor(Color.parseColor("#334155"))
            }
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 16
                leftMargin = 12
                rightMargin = 12
            }
            setOnClickListener { closeAndReturn() }
        }

        controlsWrapper.addView(modeRow)
        controlsWrapper.addView(btnCancel)

        root.addView(previewView)
        root.addView(overlayView)
        root.addView(controlsWrapper)
        setContentView(root)

        rebuildScanner()
        updateModeButtons()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            camPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun switchMode(mode: ScanOverlayView.ScanMode) {
        if (currentMode == mode) return
        currentMode = mode
        overlayView.scanMode = mode
        updateModeButtons()
        rebuildScanner()
    }

    private fun updateModeButtons() {
        fun styleButton(btn: Button, active: Boolean) {
            btn.background = GradientDrawable().apply {
                cornerRadius = 24f
                setColor(if (active) Color.parseColor("#EF4444") else Color.parseColor("#1E293B"))
            }
        }
        styleButton(btnBarcode, currentMode == ScanOverlayView.ScanMode.BARCODE)
        styleButton(btnQrCode, currentMode == ScanOverlayView.ScanMode.QR_CODE)
    }

    private fun rebuildScanner() {
        scanner?.close()
        val options = if (currentMode == ScanOverlayView.ScanMode.QR_CODE) {
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        } else {
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A,
                    Barcode.FORMAT_UPC_E,
                    Barcode.FORMAT_CODE_128,
                    Barcode.FORMAT_CODE_39,
                    Barcode.FORMAT_CODE_93,
                    Barcode.FORMAT_CODABAR,
                    Barcode.FORMAT_ITF
                )
                .build()
        }
        scanner = BarcodeScanning.getClient(options)
    }

    private fun startCamera() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }

            val analysis = ImageAnalysis.Builder()
                .setTargetResolution(Size(1280, 720))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            analysis.setAnalyzer(executor) { imageProxy ->
                val mediaImage = imageProxy.image
                val activeScanner = scanner
                if (mediaImage != null && activeScanner != null && !scanned) {
                    val image = InputImage.fromMediaImage(
                        mediaImage,
                        imageProxy.imageInfo.rotationDegrees
                    )
                    activeScanner.process(image)
                        .addOnSuccessListener { barcodes ->
                            val value = barcodes.firstOrNull()?.rawValue?.trim()
                            if (!value.isNullOrEmpty() && !scanned) {
                                scanned = true
                                runOnUiThread {
                                    ClipboardHelper.copy(this, value)
                                    val filled = BarcodeAccessibilityService.fillLastField(value)
                                    closeAndReturn(triggerBack = !filled)
                                }
                            }
                        }
                        .addOnCompleteListener { imageProxy.close() }
                } else {
                    imageProxy.close()
                }
            }

            provider.unbindAll()
            provider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis
            )
        }, ContextCompat.getMainExecutor(this))
    }

    private fun closeAndReturn(triggerBack: Boolean = false) {
        FloatingScanService.setBubbleVisible(true)
        finishAndRemoveTask()
        moveTaskToBack(true)
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
        if (triggerBack) {
            Handler(Looper.getMainLooper()).postDelayed({
                BarcodeAccessibilityService.goBackToPreviousApp()
            }, 120)
        }
    }

    override fun onDestroy() {
        FloatingScanService.setBubbleVisible(true)
        scanner?.close()
        super.onDestroy()
        executor.shutdown()
    }
}
