package pl.metronom

import android.app.Application

class MetronomApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Metronom.init(this)
    }
}
