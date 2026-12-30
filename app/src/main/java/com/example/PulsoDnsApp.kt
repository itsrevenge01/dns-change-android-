package com.example

import android.app.Application
import com.example.data.DnsRepository

class PulsoDnsApp : Application() {
  lateinit var repository: DnsRepository
    private set

  override fun onCreate() {
    super.onCreate()
    repository = DnsRepository(this)
  }
}
