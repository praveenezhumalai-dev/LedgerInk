package com.example.spendtracker

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp(Application::class)
class LedgerApplication : Hilt_LedgerApplication()
