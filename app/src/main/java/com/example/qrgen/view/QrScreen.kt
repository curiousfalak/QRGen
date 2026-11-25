package com.example.qrgen.view

import android.Manifest
import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.qrgen.R
import com.example.qrgen.viewmodel.QrUiState

import com.example.qrgen.viewmodel.QrViewModel
import com.example.qrgen.viewmodel.UiEvent


@Composable
fun QrScreen(viewModel: QrViewModel) {
    val context = LocalContext.current
    // collectAsStateWithLifecycle stops collecting when the app is in the background
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) viewModel.onSave() else viewModel.onPermissionDenied() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.Message ->
                    Toast.makeText(context, context.getString(event.resId), Toast.LENGTH_SHORT).show()

                is UiEvent.AskStoragePermission ->
                    permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)

                is UiEvent.Share -> {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        clipData = ClipData.newRawUri("QR code", event.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(send, context.getString(R.string.share_title))
                    )
                }
            }
        }
    }

    QrContent(
        state = state,
        onInputChange = viewModel::onInputChange,
        onGenerate = viewModel::onGenerate,
        onSave = viewModel::onSave,
        onShare = viewModel::onShare
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrContent(
    state: QrUiState,
    onInputChange: (String) -> Unit,
    onGenerate: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val generate = { focusManager.clearFocus(); onGenerate() }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.screen_title), fontWeight = FontWeight.SemiBold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.heading),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.subheading),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    OutlinedTextField(
                        value = state.input,
                        onValueChange = onInputChange,
                        label = { Text(stringResource(R.string.input_label)) },
                        placeholder = { Text(stringResource(R.string.input_hint)) },
                        shape = RoundedCornerShape(16.dp),
                        isError = state.errorRes != null,
                        supportingText = { state.errorRes?.let { Text(stringResource(it)) } },
                        trailingIcon = {
                            if (state.input.isNotEmpty()) {
                                IconButton(onClick = { onInputChange("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear_text))
                                }
                            }
                        },
                        minLines = 2,
                        maxLines = 5,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { generate() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { generate() },
                        enabled = !state.isLoading,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.generate), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            val bitmap = state.qrBitmap
            if (bitmap == null) {
                Text(
                    stringResource(R.string.empty_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            AnimatedVisibility(visible = bitmap != null) {
                if (bitmap != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Always white so the QR scans in dark mode too
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = stringResource(R.string.qr_description),
                                modifier = Modifier.padding(20.dp).size(260.dp)
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedButton(
                                onClick = onSave,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) { Text(stringResource(R.string.save_image)) }
                            Button(
                                onClick = onShare,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) { Text(stringResource(R.string.share)) }
                        }
                    }
                }
            }
        }
    }
}
