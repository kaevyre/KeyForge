package ua.chnu.kmp.domain.saved.model

/** Товар, збережений у локальній БД, разом із нотаткою (1:1). */
data class SavedProduct(
    val id: Long,
    val sku: String,
    val name: String,
    val productType: String,
    val brandName: String,
    val basePrice: Double,
    val stock: Int,
    val isCustomizable: Boolean,
    val isActive: Boolean,
    val savedAt: Long,
    /** v4: нотатка зберігається у двох стовпцях — заголовок (перший рядок) і текст. */
    val noteTitle: String?,
    val noteBody: String?,
) {
    /** Повний текст нотатки для редагування: заголовок + текст з нового рядка. */
    val note: String?
        get() = noteTitle?.let { listOfNotNull(it, noteBody).joinToString("\n") }
}

/** Бренд і кількість збережених товарів (результат 1:N запиту). */
data class SavedBrand(
    val id: Long,
    val name: String,
    val productCount: Int,
)
