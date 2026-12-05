package com.nh.shopbillmanager

import android.app.Application

class ShopBillApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
