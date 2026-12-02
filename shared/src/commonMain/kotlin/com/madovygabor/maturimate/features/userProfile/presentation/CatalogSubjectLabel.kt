package com.madovygabor.maturimate.features.userProfile.presentation

import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.subject_anj_b1
import maturimate.shared.generated.resources.subject_anj_b2
import maturimate.shared.generated.resources.subject_hu_mjl
import maturimate.shared.generated.resources.subject_hu_sjsl
import maturimate.shared.generated.resources.subject_mat
import maturimate.shared.generated.resources.subject_sk_sjl
import org.jetbrains.compose.resources.StringResource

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
