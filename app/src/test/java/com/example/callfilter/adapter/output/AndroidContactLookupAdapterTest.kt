package com.example.callfilter.adapter.output

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.ContactsContract
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowContentResolver

@RunWith(RobolectricTestRunner::class)
class AndroidContactLookupAdapterTest {

    private lateinit var context: Context
    private lateinit var adapter: AndroidContactLookupAdapter
    private val rows = mutableListOf<ContentValues>()

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        rows.clear()

        val provider = object : ContentProvider() {
            override fun onCreate(): Boolean = true

            override fun insert(uri: Uri, values: ContentValues?): Uri? {
                if (values != null) {
                    rows.add(ContentValues(values))
                }
                return uri
            }

            override fun query(
                uri: Uri,
                projection: Array<out String>?,
                selection: String?,
                selectionArgs: Array<out String>?,
                sortOrder: String?
            ): Cursor {
                val cols = projection ?: arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER
                )
                val cursor = MatrixCursor(cols)
                for (row in rows) {
                    val valuesRow = cols.map { col ->
                        when (col) {
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME ->
                                row.getAsString(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                            ContactsContract.CommonDataKinds.Phone.NUMBER ->
                                row.getAsString(ContactsContract.CommonDataKinds.Phone.NUMBER)
                            ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER ->
                                row.getAsString(ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER)
                            else -> null
                        }
                    }
                    cursor.addRow(valuesRow)
                }
                return cursor
            }

            override fun update(
                uri: Uri,
                values: ContentValues?,
                selection: String?,
                selectionArgs: Array<out String>?
            ): Int = 0

            override fun delete(
                uri: Uri,
                selection: String?,
                selectionArgs: Array<out String>?
            ): Int = 0

            override fun getType(uri: Uri): String? = null
        }

        ShadowContentResolver.registerProviderInternal(ContactsContract.AUTHORITY, provider)
        adapter = AndroidContactLookupAdapter(context)
    }

    private fun insertPhoneContact(
        displayName: String,
        number: String,
        normalizedNumber: String? = null
    ) {
        val values = ContentValues().apply {
            put(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, displayName)
            put(ContactsContract.CommonDataKinds.Phone.NUMBER, number)
            if (normalizedNumber != null) {
                put(ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER, normalizedNumber)
            }
        }
        context.contentResolver.insert(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, values)
    }

    @Test
    fun `deve encontrar contato por trecho numerico independente da formatacao`() {
        insertPhoneContact("Maria Silva", "+55 21 98765-4321", "+5521987654321")

        val byLastFive = adapter.searchContacts("98765")
        val byDddAndPrefix = adapter.searchContacts("219876")
        val byCallerIdFormat = adapter.searchContacts("021987654321")

        assertEquals(1, byLastFive.size)
        assertEquals("Maria Silva", byLastFive.first().displayName)
        assertEquals(1, byDddAndPrefix.size)
        assertEquals(1, byCallerIdFormat.size)
    }

    @Test
    fun `deve deduplicar mesmo numero salvo com formatacoes diferentes e manter numeros distintos`() {
        insertPhoneContact("João Souza", "+55 21 98765-4321", "+5521987654321")
        insertPhoneContact("João Souza", "21 98765-4321", "+5521987654321")
        insertPhoneContact("João Souza", "+55 21 91234-5678", "+5521912345678")

        val results = adapter.searchContacts("João")

        assertEquals(2, results.size)
        assertTrue(results.any { it.phoneNumber.contains("98765") })
        assertTrue(results.any { it.phoneNumber.contains("91234") })
    }

    @Test
    fun `nao deve executar busca numerica com menos de quatro digitos`() {
        insertPhoneContact("Carlos Lima", "+55 21 98765-4321", "+5521987654321")

        val results = adapter.searchContacts("987")

        assertTrue(results.isEmpty())
    }
}