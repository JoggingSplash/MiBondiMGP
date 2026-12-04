package com.mibondimgp.app

import android.app.Application
import com.mibondimgp.app.data.remote.CloudflareSessionStore
import com.mibondimgp.app.data.remote.MuniApiClient
import com.mibondimgp.app.data.remote.MuniWebViewBridge
import com.mibondimgp.app.data.repository.FavoritesStore
import com.mibondimgp.app.data.repository.TransitRepository
import org.osmdroid.config.Configuration

// principal
class MiBondiApp : Application() {

    lateinit var repository: TransitRepository
        private set

    lateinit var webViewBridge: MuniWebViewBridge
        private set

    override fun onCreate() {
        super.onCreate()
        Configuration.getInstance().userAgentValue = packageName

        val sessionStore = CloudflareSessionStore()
        webViewBridge = MuniWebViewBridge(this)
        val apiClient = MuniApiClient(sessionStore, webViewBridge)
        val favoritesStore = FavoritesStore(this)
        repository = TransitRepository(this, apiClient, sessionStore, favoritesStore)
    }
}
