package com.fungast.app.ui

import androidx.compose.runtime.Composable
import com.fungast.app.data.SpotCategory
import com.fungast.app.data.SpotQuantity
import com.fungast.app.resources.Res
import com.fungast.app.resources.category_asparagus
import com.fungast.app.resources.category_berries
import com.fungast.app.resources.category_chestnuts
import com.fungast.app.resources.category_mushrooms
import com.fungast.app.resources.category_other
import com.fungast.app.resources.compass_e
import com.fungast.app.resources.compass_n
import com.fungast.app.resources.compass_ne
import com.fungast.app.resources.compass_nw
import com.fungast.app.resources.compass_s
import com.fungast.app.resources.compass_se
import com.fungast.app.resources.compass_sw
import com.fungast.app.resources.compass_w
import com.fungast.app.resources.quantity_abundant
import com.fungast.app.resources.quantity_good
import com.fungast.app.resources.quantity_low
import org.jetbrains.compose.resources.stringResource

/** Names shown in the UI, in the app's language. */
@Composable
fun SpotCategory.displayName(): String = stringResource(
    when (this) {
        SpotCategory.MUSHROOMS -> Res.string.category_mushrooms
        SpotCategory.CHESTNUTS -> Res.string.category_chestnuts
        SpotCategory.BERRIES -> Res.string.category_berries
        SpotCategory.ASPARAGUS -> Res.string.category_asparagus
        SpotCategory.OTHER -> Res.string.category_other
    }
)

@Composable
fun SpotQuantity.displayName(): String = stringResource(
    when (this) {
        SpotQuantity.LOW -> Res.string.quantity_low
        SpotQuantity.GOOD -> Res.string.quantity_good
        SpotQuantity.ABUNDANT -> Res.string.quantity_abundant
    }
)

@Composable
fun CompassPoint.displayName(): String = stringResource(
    when (this) {
        CompassPoint.N -> Res.string.compass_n
        CompassPoint.NE -> Res.string.compass_ne
        CompassPoint.E -> Res.string.compass_e
        CompassPoint.SE -> Res.string.compass_se
        CompassPoint.S -> Res.string.compass_s
        CompassPoint.SW -> Res.string.compass_sw
        CompassPoint.W -> Res.string.compass_w
        CompassPoint.NW -> Res.string.compass_nw
    }
)
