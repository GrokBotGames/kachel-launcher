package de.grokbotgames.kachel.ui.applist

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import de.grokbotgames.kachel.apps.AppInfo
import de.grokbotgames.kachel.apps.InstalledAppsRepository
import de.grokbotgames.kachel.data.LauncherSettings
import de.grokbotgames.kachel.ui.theme.TileWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppListScreen(
    apps: List<AppInfo>,
    settings: LauncherSettings,
    onLaunch: (AppInfo) -> Unit,
    onLongPress: (AppInfo) -> Unit,
    onOpenSettings: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim()
        if (q.isEmpty()) apps
        else apps.filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
    }
    val grouped = remember(filtered) {
        filtered.groupBy { InstalledAppsRepository.sectionLetter(it.label) }
    }
    val letters = remember(grouped) { grouped.keys.sortedWith { a, b -> if (a == '#') 1 else if (b == '#') -1 else a.compareTo(b) } }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Header keys for jump: "header_A"
    val indexMap = remember(letters, grouped) {
        val map = mutableMapOf<Char, Int>()
        var i = 1 // 0 is search box
        for (letter in letters) {
            map[letter] = i
            i += 1 + (grouped[letter]?.size ?: 0)
        }
        map
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xCC111111))
            .statusBarsPadding(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(end = if (settings.featureLetterJump) 28.dp else 0.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 8.dp, bottom = 80.dp),
        ) {
            item {
                Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp, end = 8.dp)) {
                    Text("Apps", color = TileWhite, fontSize = 32.sp, fontWeight = FontWeight.Light)
                    if (settings.featureSearch) {
                        Spacer(Modifier.height(10.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.12f), RoundedCornerShape(2.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            if (query.isEmpty()) {
                                Text("Suchen", color = TileWhite.copy(alpha = 0.5f), fontSize = 16.sp)
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = TileWhite, fontSize = 16.sp),
                                cursorBrush = SolidColor(TileWhite),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            letters.forEach { letter ->
                val list = grouped[letter].orEmpty()
                item(key = "h_$letter") {
                    Text(
                        text = letter.toString(),
                        color = TileWhite,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                    )
                }
                items(list, key = { it.key }) { app ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .combinedClickable(onClick = { onLaunch(app) }, onLongClick = { onLongPress(app) })
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val bmp = remember(app.icon) {
                            app.icon?.let { runCatching { it.toBitmap(96, 96).asImageBitmap() }.getOrNull() }
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = app.label,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(36.dp),
                            )
                        } else {
                            Box(Modifier.size(36.dp).background(Color.White.copy(alpha = 0.2f)))
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(app.label, color = TileWhite, fontSize = 17.sp)
                    }
                }
            }
        }

        if (settings.featureLetterJump && query.isBlank() && letters.isNotEmpty()) {
            BoxWithConstraints(
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .padding(top = 48.dp, bottom = 80.dp, end = 2.dp),
            ) {
                val rail = ('A'..'Z').toList() + '#'
                val tall = maxHeight >= 640.dp
                val letterSize = when {
                    maxHeight >= 800.dp -> 13.sp
                    tall -> 12.sp
                    else -> 11.sp
                }
                Column(
                    Modifier.fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    rail.forEach { ch ->
                        val enabled = ch in indexMap
                        Text(
                            text = ch.toString(),
                            color = if (enabled) TileWhite else TileWhite.copy(alpha = 0.28f),
                            fontSize = letterSize,
                            modifier = Modifier
                                .weight(1f, fill = true)
                                .then(
                                    if (enabled) Modifier.combinedClickable(
                                        onClick = {
                                            val target = indexMap[ch] ?: return@combinedClickable
                                            scope.launch { listState.animateScrollToItem(target) }
                                        },
                                    ) else Modifier,
                                ),
                        )
                    }
                }
            }
        }
    }
}
