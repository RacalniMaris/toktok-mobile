package com.example.toktokfood

import android.app.Application
import com.example.toktokfood.firebase.FirebaseSync

class TokTokFoodApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseSync.start(this)
    }
}
