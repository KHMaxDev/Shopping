package com.app.compras.feature.purchases

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.app.compras.R
import com.app.compras.core.designsystem.*

@Composable
internal fun RecordPurchase(back: () -> Unit, scan: () -> Unit, write: () -> Unit) {
    Page {
        BackButton(back)
        PageHeading(stringResource(R.string.anotar_mi_compra))
        Text(stringResource(R.string.como_quieres_hacerlo))
        PrimaryButton(stringResource(R.string.escanear_ticket), scan, drawable = R.drawable.ic_camera)
        Text(stringResource(R.string.escanear_ayuda))
        SecondaryButton(stringResource(R.string.escribir_a_mano), write, icon = Icons.Outlined.Edit)
        Text(stringResource(R.string.escribir_ayuda))
    }
}
