package rs.ruffle

import android.Manifest
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import rs.ruffle.ui.theme.RuffleTheme

@Composable
fun HomeRoute(onBrowse: () -> Unit) {
    HomeScreen(onBrowse = onBrowse)
}

@Composable
fun HomeScreen(onBrowse: () -> Unit) {
    val context = LocalContext.current
    var showRationale by remember { mutableStateOf(false) }

    val legacyPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onBrowse()
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (StoragePermission.hasAccess(context)) onBrowse()
    }

    fun requestAccess() {
        // First check whether storage access is already granted.
        if (StoragePermission.hasAccess(context)) {
            onBrowse()
            return
        }
        val settings = StoragePermission.settingsIntent(context)
        if (settings == null) {
            // Android 10 and below: normal runtime permission.
            legacyPermission.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
        } else {
            showRationale = true
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Black
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Top-center current time in the letterbox area.
            CurrentTime(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp),
                color = Color.White
            )

            // Centered light logo.
            Image(
                painter = painterResource(id = R.drawable.ic_logo_light),
                contentDescription = stringResource(id = R.string.logo_description),
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(140.dp)
            )

            // Bottom-center open-file button.
            Button(
                onClick = { requestAccess() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
            ) {
                Text(stringResource(id = R.string.open_file))
            }
        }
    }

    if (showRationale) {
        AlertDialog(
            onDismissRequest = { showRationale = false },
            title = { Text(stringResource(id = R.string.open_file)) },
            text = { Text(stringResource(id = R.string.permission_rationale)) },
            confirmButton = {
                TextButton(onClick = {
                    showRationale = false
                    StoragePermission.settingsIntent(context)?.let { settingsLauncher.launch(it) }
                }) { Text(stringResource(id = R.string.grant_permission)) }
            },
            dismissButton = {
                TextButton(onClick = { showRationale = false }) {
                    Text(stringResource(id = R.string.close))
                }
            }
        )
    }
}

@Preview(name = "Home", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeScreenPreview() {
    RuffleTheme {
        HomeScreen(onBrowse = {})
    }
}
