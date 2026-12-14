package pt.guimagua.cliente.ui.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import pt.guimagua.cliente.R

/** Abas principais da barra inferior da App Cliente. */
enum class HomeTab(
    @param:StringRes val labelRes: Int,
    @param:DrawableRes val iconRes: Int,
) {
    HOME(R.string.tab_home, R.drawable.ic_tab_home),
    SERVICES(R.string.tab_services, R.drawable.ic_tab_services),
    POOLS(R.string.tab_pools, R.drawable.ic_tab_pools),
    PROFILE(R.string.tab_profile, R.drawable.ic_tab_profile),
}
