package com.wilddream.wordwhisper.app.ad

/**
 * 插屏会话频控器（进程存活期视为一次会话）。
 *
 * 能力：
 * 1. 记录本次会话已展示次数。
 * 2. 控制两次插屏的最小展示间隔。
 * 3. 控制单次会话最大展示次数。
 */
class InterstitialSessionPolicy {
    private val timeProvider: () -> Long = { System.currentTimeMillis() }

    // 频控参数放在类内部统一控制，业务层无需关心具体阈值。
    private val minIntervalMs: Long = 2_000L
    private val maxShowsPerSession: Int = 30

    private var sessionShowCount: Int = 0

    private var lastShowTimestampMs: Long = 0L

    /**
     * 仅判断当前是否允许展示，不会修改内部状态。
     */
    fun canShowNow(): Boolean {
        val nowMs = timeProvider()
        return sessionShowCount < maxShowsPerSession &&
            (nowMs - lastShowTimestampMs) >= minIntervalMs
    }

    // 业务层在真正展示成功后调用，更新会话次数与最近展示时间。
    fun markShown() {
        val nowMs = timeProvider()
        sessionShowCount += 1
        lastShowTimestampMs = nowMs
    }
}
