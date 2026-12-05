package com.nh.shopbillmanager.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.domain.model.PaperSize
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceSettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settingsFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var prefix by remember { mutableStateOf("INV-") }
    var nextNum by remember { mutableStateOf("1001") }
    var footer by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("₹") }
    var taxEnabled by remember { mutableStateOf(false) }
    var taxRate by remember { mutableStateOf("18") }
    var allowPriceOverride by remember { mutableStateOf(true) }
    var paperSize by remember { mutableStateOf(PaperSize.A4) }

    LaunchedEffect(settings) {
        prefix = settings.invoicePrefix
        nextNum = settings.nextInvoiceNumber.toString()
        footer = settings.invoiceFooter
        currency = settings.currencySymbol
        taxEnabled = settings.defaultTaxEnabled
        taxRate = MoneyUtils.fromPaise(settings.defaultTaxRateBps.toLong()).stripTrailingZeros().toPlainString()
        allowPriceOverride = settings.allowPriceOverrideInBilling
        paperSize = PaperSize.fromValue(settings.defaultPaperSize)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Invoice Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                .padding(16.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(prefix, { prefix = it }, label = { Text("Invoice Prefix") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                nextNum, { nextNum = it },
                label = { Text("Next Invoice Number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(currency, { currency = it }, label = { Text("Currency Symbol") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(footer, { footer = it }, label = { Text("Invoice Footer Message") }, modifier = Modifier.fillMaxWidth())

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Default Tax Enabled")
                Switch(checked = taxEnabled, onCheckedChange = { taxEnabled = it })
            }
            OutlinedTextField(
                taxRate, { taxRate = it },
                label = { Text("Default Tax Rate (%)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Allow Price Edit During Billing")
                Switch(checked = allowPriceOverride, onCheckedChange = { allowPriceOverride = it })
            }
            Text("Default Receipt / Invoice Size")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaperSize.entries.forEach { size ->
                    FilterChip(
                        selected = paperSize == size,
                        onClick = { paperSize = size },
                        label = { Text(size.label) }
                    )
                }
            }

            Button(
                onClick = {
                    val parsedNum = nextNum.toIntOrNull()?.coerceAtLeast(1) ?: settings.nextInvoiceNumber
                    val parsedTaxBps = MoneyUtils.parseAmountToPaise(taxRate)?.toInt() ?: settings.defaultTaxRateBps
                    viewModel.saveSettings(
                        settings.copy(
                            invoicePrefix = prefix.trim().ifBlank { "INV-" },
                            nextInvoiceNumber = parsedNum,
                            invoiceFooter = footer.trim(),
                            currencySymbol = currency.trim().ifBlank { "₹" },
                            defaultTaxEnabled = taxEnabled,
                            defaultTaxRateBps = parsedTaxBps,
                            allowPriceOverrideInBilling = allowPriceOverride,
                            defaultPaperSize = paperSize.value
                        )
                    ) {
                        scope.launch { snackbarHostState.showSnackbar("Invoice settings saved") }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Invoice Settings")
            }
        }
    }
}
