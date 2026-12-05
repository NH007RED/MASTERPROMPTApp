package com.nh.shopbillmanager.ui.billing

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.domain.model.PaperSize
import com.nh.shopbillmanager.pdf.InvoicePdfGenerator
import com.nh.shopbillmanager.ui.components.LoadingStateView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoicePreviewScreen(
    invoiceId: Long,
    viewModel: BillingViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val details by viewModel.observeInvoiceDetails(invoiceId).collectAsStateWithLifecycle(initialValue = null)
    val settings by viewModel.settingsFlow.collectAsStateWithLifecycle()

    var selectedPaper by remember(settings.defaultPaperSize) {
        mutableStateOf(PaperSize.fromValue(settings.defaultPaperSize))
    }
    var pdfFile by remember { mutableStateOf<File?>(null) }
    var renderedPages by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val saveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val file = pdfFile
        if (uri != null && file != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    InvoicePdfGenerator.savePdfToUri(context, file, uri)
                }
                snackbarHostState.showSnackbar(
                    res.fold(
                        onSuccess = { "PDF saved successfully" },
                        onFailure = { it.message ?: "Failed to save PDF" }
                    )
                )
            }
        }
    }

    LaunchedEffect(details, settings, selectedPaper) {
        val d = details ?: return@LaunchedEffect
        val (file, pages) = withContext(Dispatchers.IO) {
            val f = InvoicePdfGenerator.generateInvoicePdf(context, d, settings, selectedPaper)
            val bitmaps = InvoicePdfGenerator.renderPdfPages(f)
            f to bitmaps
        }
        pdfFile = file
        renderedPages = pages
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Invoice Preview") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { pdfFile?.let { InvoicePdfGenerator.sharePdf(context, it) } }) {
                        Icon(Icons.Default.Share, contentDescription = "Share PDF")
                    }
                    IconButton(onClick = {
                        pdfFile?.let {
                            InvoicePdfGenerator.printPdf(context, it, details?.invoice?.invoiceNumber ?: "Invoice")
                        }
                    }) {
                        Icon(Icons.Default.Print, contentDescription = "Print Invoice")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaperSize.entries.forEach { size ->
                    FilterChip(
                        selected = selectedPaper == size,
                        onClick = { selectedPaper = size },
                        label = { Text(size.label) }
                    )
                }
            }

            if (renderedPages.isEmpty()) {
                LoadingStateView(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(renderedPages) { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Invoice Page",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val name = "${details?.invoice?.invoiceNumber ?: "Invoice"}.pdf"
                        saveLauncher.launch(name)
                    },
                    enabled = pdfFile != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.SaveAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Save PDF")
                }
                Button(
                    onClick = {
                        pdfFile?.let { InvoicePdfGenerator.sharePdf(context, it) }
                    },
                    enabled = pdfFile != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
        }
    }
}
