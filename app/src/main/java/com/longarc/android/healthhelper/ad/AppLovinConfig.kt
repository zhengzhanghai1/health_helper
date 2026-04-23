package com.longarc.android.healthhelper.ad

object ApplovinConfig {
    /**
     * MAX SDK Key（从 AppLovin 控制台复制）。
     */
    const val SDK_KEY = "YOUR_APPLOVIN_SDK_KEY"

    /**
     * 插屏广告位：同类型不同页面共用一个 UnitId。
     */
    const val INTERSTITIAL_AD_UNIT_ID = "YOUR_INTERSTITIAL_AD_UNIT_ID"

    /**
     * 激励广告位：同类型不同页面共用一个 UnitId。
     */
    const val REWARDED_AD_UNIT_ID = "YOUR_REWARDED_AD_UNIT_ID"

    /**
     * 开屏广告位：全局共用一个 UnitId。
     */
    const val APP_OPEN_AD_UNIT_ID = "YOUR_APP_OPEN_AD_UNIT_ID"
}
