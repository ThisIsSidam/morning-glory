package app.morning.glory.ui.home.components.sheets

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.morning.glory.core.audio.AppSoundPlayer
import app.morning.glory.core.audio.RingtoneInfo
import app.morning.glory.core.audio.RingtonePool
import app.morning.glory.core.utils.AppPreferences
import app.morning.glory.shared.components.SwipableItem

@Composable
fun RingtoneManagerSheetBody() {
    val context = LocalContext.current
    val player = remember { AppSoundPlayer(context) }
    val defaultUri = remember { RingtonePool.defaultInfo(context).uri }

    // What the sheet shows comes from RingtonePool: the default row is just another entry that
    // disappears when hidden and returns when the last other sound is removed.
    var ringtones by remember { mutableStateOf(RingtonePool.visible(context)) }
    var selectedUri by remember { mutableStateOf(RingtonePool.effectiveSelection(context)) }
    var hasSaved by remember { mutableStateOf(AppPreferences.getRingtoneList().isNotEmpty()) }
    var playingUri by remember { mutableStateOf<Uri?>(null) }
    var randomizeOn by remember { mutableStateOf(AppPreferences.randomizeRingtones) }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val intentData: Intent? = result.data

            val uri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intentData?.getParcelableExtra(
                    RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                    Uri::class.java
                )
            } else {
                @Suppress("DEPRECATION")
                intentData?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }

            uri?.let {
                val ringtone = RingtoneManager.getRingtone(context, it)
                val name = ringtone.getTitle(context)

                AppPreferences.addRingtone(RingtoneInfo(name, it))
            }
        }
    }

    DisposableEffect(Unit) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            when (key) {
                AppPreferences.RINGTONE_LIST_KEY,
                AppPreferences.DEFAULT_RINGTONE_HIDDEN_KEY,
                AppPreferences.SELECTED_RINGTONE_KEY -> {
                    ringtones = RingtonePool.visible(context)
                    selectedUri = RingtonePool.effectiveSelection(context)
                    hasSaved = AppPreferences.getRingtoneList().isNotEmpty()
                }

                AppPreferences.RANDOMIZE_RINGTONES_KEY -> {
                    randomizeOn = AppPreferences.randomizeRingtones
                }
            }
        }

        AppPreferences.registerListener(listener)
        onDispose {
            player.release()
            AppPreferences.unregisterListener(listener)
        }
    }

    // A sound that is removed while its preview plays must not keep playing without a stop button
    LaunchedEffect(ringtones) {
        val playing = playingUri
        if (playing != null && ringtones.none { it.uri == playing }) {
            player.stop()
            playingUri = null
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .animateContentSize()
            .fillMaxWidth(),
    ) {
        Text(
            text = "Ringtones",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 16.dp)
        )
        LazyColumn(
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(ringtones, key = { it.uri.toString() }) { ringtoneInfo ->
                val isDefault = ringtoneInfo.uri == defaultUri
                SwipableItem(
                    // The default can only be swiped away while another sound exists
                    enabled = !isDefault || hasSaved,
                    onDismiss = {
                        if (isDefault) {
                            RingtonePool.hideDefault(context)
                        } else {
                            RingtonePool.remove(context, ringtoneInfo)
                        }
                    },
                    modifier = Modifier
                        .animateItem()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    RingtoneListItem(
                        ringtoneInfo = ringtoneInfo,
                        isPlaying = playingUri == ringtoneInfo.uri,
                        isSelected = selectedUri == ringtoneInfo.uri,
                        isRandomizeOn = randomizeOn,
                        trailingAction = {
                            if (playingUri == ringtoneInfo.uri) {
                                player.stop()
                                playingUri = null
                            } else {
                                player.playPreview(ringtoneInfo.uri)
                                playingUri = ringtoneInfo.uri
                            }
                        }
                    )
                }
            }
        }
        Button(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            onClick = {
                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Select Alarm Sound")
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, null as Uri?)
                }
                ringtonePickerLauncher.launch(intent)
            }) {
            Text(modifier = Modifier.padding(vertical = 4.dp), text = "Add Ringtone")
        }

        OptionsTile(
            title = "Randomize Ringtones",
            description = "Play a random sound from the list above for each alarm",
            icon = Icons.Default.Shuffle,
            onClick = { AppPreferences.randomizeRingtones = !randomizeOn },
            trailingContent = {
                Switch(
                    checked = randomizeOn,
                    onCheckedChange = { AppPreferences.randomizeRingtones = it }
                )
            },
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        if (hasSaved) {
            Spacer(modifier = Modifier.padding(top = 8.dp))
            Text(
                text = "Swipe to remove a sound",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(8.dp)
            )
        }
        Spacer(modifier = Modifier.padding(vertical = 16.dp))
    }
}
