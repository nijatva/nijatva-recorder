package `in`.nijatva.recorder.ui

import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import `in`.nijatva.recorder.R
import `in`.nijatva.recorder.data.Recording
import `in`.nijatva.recorder.data.Recordings
import java.io.File

@Composable
fun RecorderScreen() {
    val context = LocalContext.current
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var recording by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(0) }
    var version by remember { mutableIntStateOf(0) }
    var playingId by remember { mutableStateOf<Long?>(null) }
    var target by remember { mutableStateOf<File?>(null) }

    val list = remember(version) { Recordings.load(context) }

    LaunchedEffect(recording) {
        while (recording) {
            delay(1000)
            seconds++
        }
    }

    // A recorder or a player left open is a microphone or a speaker left on.
    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop(); recorder?.release() }
            runCatching { player?.release() }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "%d:%02d".format(seconds / 60, seconds % 60),
            style = MaterialTheme.typography.displayLarge,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(vertical = 16.dp),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    if (recording) {
                        runCatching { recorder?.stop() }
                        runCatching { recorder?.release() }
                        recorder = null
                        recording = false
                        val file = target
                        if (file != null && file.length() > 0) {
                            Recordings.add(
                                context,
                                Recording(
                                    id = System.currentTimeMillis(),
                                    file = file.name,
                                    at = System.currentTimeMillis(),
                                    seconds = seconds,
                                ),
                            )
                        }
                        target = null
                        seconds = 0
                        version++
                    } else {
                        val file = File(Recordings.dir(context), "rec-${System.currentTimeMillis()}.m4a")
                        val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
                        runCatching {
                            r.setAudioSource(MediaRecorder.AudioSource.MIC)
                            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                            r.setOutputFile(file.absolutePath)
                            r.prepare()
                            r.start()
                        }.onSuccess {
                            recorder = r
                            target = file
                            seconds = 0
                            recording = true
                        }.onFailure {
                            runCatching { r.release() }
                        }
                    }
                },
            ) {
                Text(stringResource(if (recording) R.string.stop else R.string.record))
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(vertical = 16.dp))

        if (list.isEmpty()) {
            Text(
                text = stringResource(R.string.no_recordings),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn {
                items(list, key = { it.id }) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.file, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = item.label(),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(onClick = {
                            if (playingId == item.id) {
                                runCatching { player?.stop() }
                                runCatching { player?.release() }
                                player = null
                                playingId = null
                            } else {
                                runCatching { player?.release() }
                                player = MediaPlayer().apply {
                                    setDataSource(File(Recordings.dir(context), item.file).absolutePath)
                                    prepare()
                                    start()
                                }
                                playingId = item.id
                            }
                        }) {
                            Text(stringResource(if (playingId == item.id) R.string.pause else R.string.play))
                        }
                        TextButton(onClick = {
                            Recordings.remove(context, item)
                            version++
                        }) { Text(stringResource(R.string.delete)) }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}
