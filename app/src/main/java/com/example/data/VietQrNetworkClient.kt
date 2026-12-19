package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object VietQrNetworkClient {
    private const val BANKS_API_URL = "https://api.vietqr.io/v2/banks"
    private const val QUICK_LINK_BASE = "https://img.vietqr.io/image"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Builds the official public VietQR.io Quick Link URL (no API key required).
     */
    fun buildQuickLinkUrl(
        bankBin: String,
        accountNumber: String,
        amountVnd: Long = 0L,
        transferNote: String = "",
        accountHolder: String = "",
        template: String = "compact2"
    ): String {
        val cleanBin = bankBin.filter { it.isDigit() }.take(6)
        val cleanAccount = accountNumber.trim().replace(" ", "")
        val builder = Uri.parse("$QUICK_LINK_BASE/$cleanBin-$cleanAccount-$template.png")
            .buildUpon()
        if (amountVnd > 0L) {
            builder.appendQueryParameter("amount", amountVnd.toString())
        }
        if (transferNote.isNotBlank()) {
            builder.appendQueryParameter("addInfo", transferNote.trim())
        }
        if (accountHolder.isNotBlank()) {
            builder.appendQueryParameter("accountName", accountHolder.trim())
        }
        return builder.build().toString()
    }

    /**
     * Fetches the full list of NAPAS banks & e-wallets (including MoMo, ViettelMoney, VNPTMoney)
     * with official logo URLs from the public VietQR.io v2 endpoint.
     */
    suspend fun fetchBanks(): List<CachedBankEntity>? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(BANKS_API_URL)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string() ?: return@runCatching null
                parseBanksJson(body)
            }
        }.getOrNull()
    }

    internal fun parseBanksJson(rawJson: String): List<CachedBankEntity> {
        val root = JSONObject(rawJson)
        val dataArray = root.optJSONArray("data") ?: return emptyList()
        val now = System.currentTimeMillis()
        val results = ArrayList<CachedBankEntity>(dataArray.length())

        for (i in 0 until dataArray.length()) {
            val item = dataArray.optJSONObject(i) ?: continue
            val bin = item.optString("bin").filter { it.isDigit() }
            if (bin.length != 6) continue
            val code = item.optString("code").trim()
            val shortName = item.optString("shortName")
                .ifBlank { item.optString("short_name") }
                .ifBlank { code }
                .trim()
            val fullName = item.optString("name").ifBlank { shortName }.trim()
            val logoUrl = item.optString("logo").trim()
            val transferSupported = item.optInt("transferSupported", 1)

            results.add(
                CachedBankEntity(
                    bin = bin,
                    code = code.ifBlank { shortName.uppercase() },
                    shortName = shortName,
                    fullName = fullName,
                    logoUrl = logoUrl,
                    transferSupported = transferSupported,
                    updatedAt = now
                )
            )
        }
        return results
    }

    /**
     * Downloads a remote PNG/JPEG image as a Bitmap (used for embedding official bank logos
     * or exporting img.vietqr.io templates to Gallery / Sharesheet).
     */
    suspend fun downloadBitmap(url: String): Bitmap? = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext null
        runCatching {
            val request = Request.Builder().url(url).build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val bytes = response.body?.bytes() ?: return@runCatching null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }
}
