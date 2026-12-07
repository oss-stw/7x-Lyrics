package com.aalyrics.car.browser

import com.google.android.apps.auto.sdk.CarActivity
import com.google.android.apps.auto.sdk.CarActivityService

/** Dash Browser's car entry point: a second legacy projection app in the same package as Dash Lyrics. */
class BrowserCarService : CarActivityService() {
    override fun getCarActivity(): Class<out CarActivity> = BrowserCarActivity::class.java
}
