package pt.guimagua.cliente.ui.servicos.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

@Composable
fun BottomNavigationBar(
    modifier: Modifier = Modifier,
    selectedTab: Int = 1,
    onTabSelected: (Int) -> Unit = {}
) {
    NavigationBar(modifier = modifier) {
        NavigationBarItem(
            icon = { Icon(Icons.Default.Home, contentDescription = "Início") },
            label = { Text("Início") },
            selected = selectedTab == 0,
            onClick = { onTabSelected(0) },
            modifier = Modifier.semantics { role = Role.Tab }
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Build, contentDescription = "Serviços") },
            label = { Text("Serviços") },
            selected = selectedTab == 1,
            onClick = { onTabSelected(1) },
            modifier = Modifier.semantics { role = Role.Tab }
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Place, contentDescription = "Piscinas") },
            label = { Text("Piscinas") },
            selected = selectedTab == 2,
            onClick = { onTabSelected(2) },
            modifier = Modifier.semantics { role = Role.Tab }
        )
        NavigationBarItem(
            icon = { Icon(Icons.Default.Person, contentDescription = "Perfil") },
            label = { Text("Perfil") },
            selected = selectedTab == 3,
            onClick = { onTabSelected(3) },
            modifier = Modifier.semantics { role = Role.Tab }
        )
    }
}
