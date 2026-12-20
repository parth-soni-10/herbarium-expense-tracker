package com.herbarium.app.ui.common

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Height of the floating bottom bar itself. */
val FloatingBarHeight: Dp = 68.dp

/** Space between the floating bottom bar and the system navigation bar. */
val FloatingBarBottomMargin: Dp = 10.dp

/** Empty space kept between the last list item and the floating bottom bar. */
val FloatingBarClearance: Dp = 44.dp

/** Bottom padding for a scrolling page that sits under the floating bottom bar. */
fun floatingBarContentPadding(navigationBarBottom: Dp): Dp =
    navigationBarBottom + FloatingBarHeight + FloatingBarBottomMargin + FloatingBarClearance

/** Distance from the window bottom to the top of the floating bottom bar. */
fun floatingBarFootprint(navigationBarBottom: Dp): Dp =
    navigationBarBottom + FloatingBarHeight + FloatingBarBottomMargin
