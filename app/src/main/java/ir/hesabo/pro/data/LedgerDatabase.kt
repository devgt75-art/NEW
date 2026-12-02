package ir.hesabo.pro.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class Customer(val id: Long, val name: String, val phone: String, val balance: Long)
data class LedgerEntry(val id: Long, val amount: Long, val kind: String, val note: String, val createdAt: Long)

class LedgerDatabase(context: Context) : SQLiteOpenHelper(context, "hesabo.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE customers(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,phone TEXT NOT NULL DEFAULT '',created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE entries(id INTEGER PRIMARY KEY AUTOINCREMENT,customer_id INTEGER NOT NULL,amount INTEGER NOT NULL CHECK(amount>0),kind TEXT NOT NULL CHECK(kind IN ('DEBT','PAYMENT')),note TEXT NOT NULL DEFAULT '',created_at INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX idx_entries_customer ON entries(customer_id,created_at)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) { }

    fun customers(query: String = ""): List<Customer> {
        val out = mutableListOf<Customer>()
        readableDatabase.rawQuery("SELECT c.id,c.name,c.phone,COALESCE(SUM(CASE WHEN e.kind='DEBT' THEN e.amount ELSE -e.amount END),0) FROM customers c LEFT JOIN entries e ON e.customer_id=c.id WHERE c.name LIKE ? OR c.phone LIKE ? GROUP BY c.id ORDER BY c.id DESC", arrayOf("%" + query + "%", "%" + query + "%")).use { c ->
            while (c.moveToNext()) out.add(Customer(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3)))
        }
        return out
    }
    fun addCustomer(name: String, phone: String): Long {
        require(name.isNotBlank())
        val v = ContentValues().apply { put("name", name.trim()); put("phone", phone.trim()); put("created_at", System.currentTimeMillis()) }
        return writableDatabase.insertOrThrow("customers", null, v)
    }
    fun addEntry(customerId: Long, amount: Long, kind: String, note: String) {
        require(amount > 0 && (kind == "DEBT" || kind == "PAYMENT"))
        val v = ContentValues().apply { put("customer_id", customerId); put("amount", amount); put("kind", kind); put("note", note.trim()); put("created_at", System.currentTimeMillis()) }
        writableDatabase.insertOrThrow("entries", null, v)
    }
    fun entries(customerId: Long): List<LedgerEntry> {
        val out = mutableListOf<LedgerEntry>()
        readableDatabase.rawQuery("SELECT id,amount,kind,note,created_at FROM entries WHERE customer_id=? ORDER BY created_at DESC", arrayOf(customerId.toString())).use { c ->
            while (c.moveToNext()) out.add(LedgerEntry(c.getLong(0), c.getLong(1), c.getString(2), c.getString(3), c.getLong(4)))
        }
        return out
    }
    fun deleteCustomer(id: Long) {
        writableDatabase.beginTransaction()
        try { writableDatabase.delete("entries", "customer_id=?", arrayOf(id.toString())); writableDatabase.delete("customers", "id=?", arrayOf(id.toString())); writableDatabase.setTransactionSuccessful() }
        finally { writableDatabase.endTransaction() }
    }
}
