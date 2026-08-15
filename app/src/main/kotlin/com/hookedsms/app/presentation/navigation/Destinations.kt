package com.hookedsms.app.presentation.navigation

sealed class Destination(val route: String) {
    data object Messages : Destination("messages")
    data object Settings : Destination("settings")
}
