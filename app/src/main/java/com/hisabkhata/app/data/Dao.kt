package com.hisabkhata.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ShopDao {
    @Query("SELECT * FROM shops ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Shop>>

    @Query("SELECT * FROM shops")
    suspend fun getAll(): List<Shop>

    @Query("SELECT * FROM shops WHERE uuid = :uuid LIMIT 1")
    suspend fun byUuid(uuid: String): Shop?

    @Insert suspend fun insert(shop: Shop): Long
    @Update suspend fun update(shop: Shop)
    @Delete suspend fun delete(shop: Shop)
}

@Dao
interface PersonDao {
    @Query("SELECT * FROM persons ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<Person>>

    @Query("SELECT * FROM persons")
    suspend fun getAll(): List<Person>

    @Query("SELECT * FROM persons WHERE uuid = :uuid LIMIT 1")
    suspend fun byUuid(uuid: String): Person?

    @Insert suspend fun insert(person: Person): Long
    @Update suspend fun update(person: Person)
    @Delete suspend fun delete(person: Person)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY kind, name COLLATE NOCASE")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories")
    suspend fun getAll(): List<Category>

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Query("SELECT * FROM categories WHERE uuid = :uuid LIMIT 1")
    suspend fun byUuid(uuid: String): Category?

    @Insert suspend fun insert(category: Category): Long
    @Insert suspend fun insertAll(categories: List<Category>)
    @Update suspend fun update(category: Category)
    @Delete suspend fun delete(category: Category)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY epochDay DESC, createdAt DESC")
    fun observeAll(): Flow<List<LedgerTransaction>>

    @Query("SELECT * FROM transactions ORDER BY epochDay ASC, createdAt ASC")
    suspend fun getAll(): List<LedgerTransaction>

    @Query("SELECT * FROM transactions WHERE uuid = :uuid LIMIT 1")
    suspend fun byUuid(uuid: String): LedgerTransaction?

    @Insert suspend fun insert(tx: LedgerTransaction): Long
    @Update suspend fun update(tx: LedgerTransaction)
    @Delete suspend fun delete(tx: LedgerTransaction)

    @Query("SELECT * FROM transaction_items WHERE transactionId = :txId")
    suspend fun itemsFor(txId: Long): List<TransactionItem>

    @Query("SELECT * FROM transaction_items")
    fun observeAllItems(): Flow<List<TransactionItem>>

    @Query("SELECT * FROM transaction_items")
    suspend fun getAllItems(): List<TransactionItem>

    @Insert suspend fun insertItems(items: List<TransactionItem>)

    @Query("DELETE FROM transaction_items WHERE transactionId = :txId")
    suspend fun deleteItemsFor(txId: Long)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY triggerAtMillis ASC")
    fun observeAll(): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders")
    suspend fun getAll(): List<Reminder>

    @Query("SELECT * FROM reminders WHERE uuid = :uuid LIMIT 1")
    suspend fun byUuid(uuid: String): Reminder?

    @Insert suspend fun insert(reminder: Reminder): Long
    @Update suspend fun update(reminder: Reminder)
    @Delete suspend fun delete(reminder: Reminder)
}

@Dao
interface AuditDao {
    @Insert suspend fun insert(log: AuditLog)

    @Query("SELECT * FROM audit_log ORDER BY createdAt DESC LIMIT 200")
    fun observeRecent(): Flow<List<AuditLog>>
}
