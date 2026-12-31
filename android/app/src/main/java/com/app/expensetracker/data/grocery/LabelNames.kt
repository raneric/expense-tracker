package com.app.expensetracker.data.grocery

import android.content.Context
import androidx.core.content.edit
import com.app.expensetracker.model.ShelfLabel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** The names the user has given to scanned products, so that each one is corrected only once. */
interface LabelNames {
    fun nameFor(label: ShelfLabel): String?

    fun remember(label: ShelfLabel, name: String)
}

/** Kept on this phone only. */
class SavedLabelNames @Inject constructor(@ApplicationContext context: Context) : LabelNames {
    private val saved = context.getSharedPreferences("label_names", Context.MODE_PRIVATE)

    override fun nameFor(label: ShelfLabel): String? = label.keys().firstNotNullOfOrNull { saved.getString(it, null) }

    override fun remember(label: ShelfLabel, name: String) = saved.edit {
        label.keys().forEach { putString(it, name) }
    }

    /** The barcode first: it's surer than the text, but it isn't always on the label or readable. */
    private fun ShelfLabel.keys() = listOfNotNull(barcode, productLine?.uppercase())
}
