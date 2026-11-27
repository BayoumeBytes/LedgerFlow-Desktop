package org.example.ktckmp.features.payments.data

data class PaymentListQuery(val from: String, val to: String, val reference: String = "", val method: String = "", val status: String = "")
