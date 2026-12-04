package com.madovygabor.maturimate.features.userProfile.presentation

import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.subject_anj_b1
import maturimate.shared.generated.resources.subject_anj_b2
import maturimate.shared.generated.resources.subject_hu_mjl
import maturimate.shared.generated.resources.subject_hu_sjsl
import maturimate.shared.generated.resources.subject_mat
import maturimate.shared.generated.resources.subject_sk_sjl
import androidx.compose.runtime.Composable
import com.madovygabor.maturimate.core.presentation.locale.LocalAppLocale
import com.madovygabor.maturimate.features.learning.domain.model.Subject
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The subject's name in the app language. */
val CatalogSubject.label: StringResource
    get() = when (this) {
        CatalogSubject.HUNGARIAN -> Res.string.subject_hu_mjl
        CatalogSubject.SLOVAK_HU -> Res.string.subject_hu_sjsl
        CatalogSubject.SLOVAK -> Res.string.subject_sk_sjl
        CatalogSubject.ENGLISH_B1 -> Res.string.subject_anj_b1
        CatalogSubject.ENGLISH_B2 -> Res.string.subject_anj_b2
        CatalogSubject.MATHEMATICS -> Res.string.subject_mat
    }

/** The name stored with the subject for the app language: Hungarian for "hu", Slovak for every other language. */
fun Subject.nameIn(language: String): String = if (language == "hu") nameHu else nameSk

/** The subject's name in the app language: the string resource of a catalog subject, else the stored name. */
@Composable
fun subjectName(subject: Subject): String =
    CatalogSubject.byId(subject.id)?.let { stringResource(it.label) } ?: subject.nameIn(LocalAppLocale.current)
