package com.example.ui.navigation

object SafeBuddyRoutes {
    const val HOME = "home"
    const val CHECKER = "checker"
    const val GUIDE_PATTERN = "guide/{guideId}"
    const val HELP = "help"

    fun guideRoute(guideId: String): String = "guide/$guideId"
}
