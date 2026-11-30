package com.aicbim.aicbimclientes.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.ui.graphics.vector.ImageVector

enum class BottomNavItem(val label: String, val icon: ImageVector) {
    PROYECTOS("Proyectos", Icons.Filled.Home),
    COTIZACIONES("Cotizaciones", Icons.Filled.List),
    PERFIL("Perfil", Icons.Filled.Person)
}