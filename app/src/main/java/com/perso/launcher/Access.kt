package com.perso.launcher

import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics

// Descriptions pour TalkBack : les icônes sont dessinées à la main et les gestes de l'accueil n'ont pas de bouton.

/** Titre de la ligne en cours, repris par l'interrupteur qu'elle contient. */
val LocalRowTitle = compositionLocalOf { "" }

fun Modifier.described(text: String): Modifier = semantics { contentDescription = text }

/** Actions proposées par le menu de TalkBack, à la place des gestes. */
fun Modifier.actions(vararg actions: Pair<String, () -> Unit>): Modifier = semantics {
    customActions = actions.map { (label, run) -> CustomAccessibilityAction(label) { run(); true } }
}

@Composable
fun RowSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val title = LocalRowTitle.current
    Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = if (title.isEmpty()) Modifier else Modifier.described(title))
}
