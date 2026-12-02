package rs.ruffle

import android.net.Uri
import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File

@Composable
fun FileBrowserRoute(
    onBack: () -> Unit,
    onFileSelected: (Uri) -> Unit
) {
    FileBrowserScreen(onBack = onBack, onFileSelected = onFileSelected)
}

private val PLAYABLE_EXTENSIONS = setOf("swf", "spl")

private fun isPlayable(file: File): Boolean =
    file.extension.lowercase() in PLAYABLE_EXTENSIONS

// Width of the reserved letterbox band on every side. The time and up button live inside these
// bands, while the list fills the whole inset region and is not shrunk further.
private val EDGE = 35.dp

@Composable
fun FileBrowserScreen(
    onBack: () -> Unit,
    onFileSelected: (Uri) -> Unit
) {
    val context = LocalContext.current
    val root = remember { Environment.getExternalStorageDirectory() }
    var currentDir by remember { mutableStateOf(root) }

    val entries = remember(currentDir) {
        currentDir.listFiles()
            ?.filter { it.isDirectory || isPlayable(it) }
            ?.sortedWith(
                compareByDescending<File> { it.isDirectory }
                    .thenBy { it.name.lowercase() }
            )
            .orEmpty()
    }

    fun goUp() {
        val parent = currentDir.parentFile
        if (currentDir == root || parent == null || !parent.canRead()) {
            onBack()
        } else {
            currentDir = parent
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // The list fills the whole screen; its 35dp content padding is what keeps items inside
        // the round visible area (the "already reserved" space).
        if (entries.isEmpty()) {
            Text(
                text = stringResource(id = R.string.empty_folder),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    // Physically constrain the list to the central inset rectangle so items can
                    // never scroll into the top/bottom letterbox bands (and under the time).
                    .padding(EDGE)
                    .clipToBounds(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(entries) { file ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (file.isDirectory) {
                                    currentDir = file
                                } else {
                                    val authority = "${context.packageName}.fileprovider"
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        authority,
                                        file
                                    )
                                    onFileSelected(uri)
                                }
                            }
                            .padding(vertical = 10.dp, horizontal = 8.dp)
                    ) {
                        Text(
                            text = if (file.isDirectory) {
                                "▸ ${file.name}/"
                            } else {
                                "• ${file.name}"
                            },
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Compact time overlay in the top letterbox band.
        CurrentTime(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 6.dp),
            color = Color.White
        )

        // Compact up-level button overlay in the bottom letterbox band.
        Button(
            onClick = { goUp() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)
        ) {
            Text(
                text = stringResource(id = R.string.parent_folder),
                fontSize = 12.sp
            )
        }
    }
}
