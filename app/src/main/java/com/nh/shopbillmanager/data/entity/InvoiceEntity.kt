package com.nh.shopbillmanager.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "invoices",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["invoiceNumber"], unique = true),
        Index(value = ["customerId"]),
        Index(value = ["status"]),
        Index(value = ["invoiceDate"])
    ]
)
data class InvoiceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val invoiceNumber: String,
    val customerId: Long? = null,
    val customerNameSnapshot: String,
    val customerMobileSnapshot: String = "",
    val customerAddressSnapshot: String = "",
    val status: String = "DRAFT", // DRAFT, FINALIZED, CANCELLED
    val subtotalPaise: Long = 0L,
    val itemDiscountTotalPaise: Long = 0L,
    val overallDiscountPaise: Long = 0L,
    val taxEnabled: Boolean = false,
    val taxRateBps: Int = 0,
    val taxPaise: Long = 0L,
    val grandTotalPaise: Long = 0L,
    val paidAmountPaise: Long = 0L,
    val dueAmountPaise: Long = 0L,
    val paymentStatus: String = "PENDING", // PAID, PARTIAL, PENDING
    val estimatedCostPaise: Long = 0L,
    val notes: String = "",
    val invoiceDate: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
