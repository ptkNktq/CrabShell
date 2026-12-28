package app.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.Screen
import core.ui.components.AppIconButton

@Composable
fun Sidebar(
    currentScreen: Screen,
    onNavigate: (Screen) -> Unit,
    onSignOut: () -> Unit,
    version: String,
    isAdmin: Boolean = false,
    isBot: Boolean = false,
    expandable: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    val effectiveExpanded = expandable && expanded
    val sidebarWidth by animateDpAsState(targetValue = if (effectiveExpanded) 240.dp else 72.dp)

    Surface(
        modifier = Modifier.fillMaxHeight().width(sidebarWidth),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Column(modifier = Modifier.fillMaxHeight().padding(vertical = 8.dp)) {
            if (expandable) {
                AppIconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    debounceMillis = 0,
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "サイドバー切替",
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(56.dp))
            }

            NavigationContent(
                currentScreen = currentScreen,
                onNavigate = onNavigate,
                onSignOut = onSignOut,
                version = version,
                isAdmin = isAdmin,
                isBot = isBot,
                expanded = sidebarWidth >= 240.dp,
            )
        }
    }
}
