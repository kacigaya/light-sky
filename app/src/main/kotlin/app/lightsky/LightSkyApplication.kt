package app.lightsky

import android.app.Application
import app.lightsky.data.appGraph

class lightSkyApplication : Application() {
    val graph by lazy { appGraph(this) }
}
