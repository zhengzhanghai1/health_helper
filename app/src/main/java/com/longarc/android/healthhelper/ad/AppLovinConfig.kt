package com.longarc.android.healthhelper.ad

object ApplovinConfig {
    /**
     * MAX SDK Key（从 AppLovin 控制台复制）。
     */
    const val SDK_KEY = "dVCQq8HaJgM1QglElo4_GTDi50IZgN20Lp4_vdF_34RIfBZ6l_VkJt0bBFRqcb7yWc43LxrIfwcxyosrrCJQt6"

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

    /**
     * Banner 广告位：同类型不同页面共用一个 UnitId。
     */
    const val BANNER_AD_UNIT_ID = "YOUR_BANNER_AD_UNIT_ID"

    /**
     * MREC 广告位：同类型不同页面共用一个 UnitId。
     */
    const val MREC_AD_UNIT_ID = "YOUR_MREC_AD_UNIT_ID"

    /**
     * Native 广告位：同类型不同页面共用一个 UnitId。
     */
    const val NATIVE_AD_UNIT_ID = "YOUR_NATIVE_AD_UNIT_ID"
}
