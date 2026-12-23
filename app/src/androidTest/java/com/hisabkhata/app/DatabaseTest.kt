package com.hisabkhata.app

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hisabkhata.app.data.AppDatabase
import com.hisabkhata.app.data.PurchaseItemInput
import com.hisabkhata.app.data.Repository
import com.hisabkhata.app.domain.Finance
import com.hisabkhata.app.domain.FinanceTx
import com.hisabkhata.app.domain.TxType
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented Room test. Requires an emulator/device; not run in CI-less
 * environments without /dev/kvm.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: Repository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        repo = Repository(db)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun shopPurchaseWithPartialPaymentDerivesDue() = runBlocking {
        val shopId = repo.addShop("রহমান স্টোর", "", "", "", "", 120_000, 20_000)
        repo.addPurchase(
            shopId = shopId,
            epochDay = 20_001,
            items = listOf(
                PurchaseItemInput("চাল", 1.0, "বস্তা", 50_000),
                PurchaseItemInput("ডাল", 1.0, "কেজি", 20_000),
                PurchaseItemInput("তেল", 1.0, "লিটার", 30_000)
            ),
            paidPoisha = 50_000,
            paymentMethod = "নগদ",
            note = ""
        )
        val financeTxs = repo.allTransactions().map {
            FinanceTx(TxType.valueOf(it.type), it.amountPoisha, it.epochDay, it.shopId)
        }
        // 1200 opening + 1000 purchase - 500 paid = 1700 taka due
        assertEquals(170_000L, Finance.shopDue(financeTxs, shopId))
        assertEquals(3, repo.allItems().size)
    }
}
