package com.example.balloonpop.ads

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

/**
 * AdMobManager manages Google Mobile Ads SDK lifecycle.
 * Handles App Open, Interstitial, and Rewarded Video Ads.
 *
 * Pass 5 (audit §2.1): Google test/sample units may ONLY ever load in
 * debuggable (debug) builds — the runtime equivalent of BuildConfig.DEBUG
 * (this project does not enable the BuildConfig build feature). A release
 * build always loads the production units, and a production no-fill simply
 * means "no ad this time": the show functions degrade gracefully to their
 * onDismiss callback. This guarantees a Play release can never serve
 * zero-revenue test creatives to players.
 */
object AdMobManager {
    private const val TAG = "AdMobManager"

    // --- Production Ad Units provided by user ---
    const val APP_ID = "ca-app-pub-5098386592651454~7436641428"
    const val PROD_APP_OPEN_ID = "ca-app-pub-5098386592651454/3949831719"
    const val PROD_INTERSTITIAL_ID = "ca-app-pub-5098386592651454/7208129455"
    const val PROD_REWARDED_ID = "ca-app-pub-5098386592651454/4581966114"

    // --- Official Google Sample / Test Ad Unit IDs (Guaranteed 100% fill rate for verification) ---
    const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"
    const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"

    private val mainHandler = Handler(Looper.getMainLooper())

    var isInitialized = false
        private set

    // Status tracking for in-app diagnostics
    var lastAppOpenStatus: String = "Not loaded"
        private set
    var lastInterstitialStatus: String = "Not loaded"
        private set
    var lastRewardedStatus: String = "Not loaded"
        private set

    /**
     * True only for debuggable (debug) builds. Gates every use of the Google
     * test ad units: in a release build the test units can never be chosen,
     * even if a caller passes isFallback = true — the loaders clamp the
     * choice back to the production unit.
     *
     * Pass 18: debuggable builds now request the TEST units FIRST (they
     * used to load production first and only fall back to test after a
     * no-fill, which made every ad flow untestable whenever production had
     * no fill — e.g. on emulators). Release behaviour is unchanged:
     * production units only.
     */
    private fun isDebuggable(context: Context): Boolean {
        return (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    // Cached Ad instances
    private var appOpenAd: AppOpenAd? = null
    private var isAppOpenLoading = false
    private var appOpenWaitCallback: (() -> Unit)? = null

    // Pass 30 (audit A1/A2): app-open ads had NO show cooldown (one on
    // nearly every cold start / return to background) and the cached ad
    // never expired. Both are now bounded at 4 hours — Google's own
    // guidance caps cached app-open ads at ~4h.
    private const val APP_OPEN_COOLDOWN_MS = 4 * 60 * 60 * 1000L
    private const val APP_OPEN_CACHE_MAX_AGE_MS = 4 * 60 * 60 * 1000L
    private var lastAppOpenShownTimeMillis = 0L
    private var appOpenLoadedTimeMillis = 0L

    private var interstitialAd: InterstitialAd? = null
    private var isInterstitialLoading = false

    private var rewardedAd: RewardedAd? = null
    private var isRewardedLoading = false

    // Pass 40: callbacks waiting on an in-flight rewarded load. loadRewardedAd
    // used to invoke onLoaded immediately even while a load was in progress,
    // so showRewardedAd's "wait for the load" branch never actually waited —
    // a tap while loading always ended in "tap again in a moment".
    private val rewardedLoadWaiters = mutableListOf<() -> Unit>()

    /** Pass 40: release every callback queued while a rewarded load was in flight. */
    private fun drainRewardedLoadWaiters() {
        if (rewardedLoadWaiters.isEmpty()) return
        val waiters = rewardedLoadWaiters.toList()
        rewardedLoadWaiters.clear()
        waiters.forEach { it() }
    }

    private val _isShowingAdFlow = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isShowingAdFlow: kotlinx.coroutines.flow.StateFlow<Boolean> = _isShowingAdFlow

    var isAdShowing: Boolean = false
        private set

    const val INTERSTITIAL_COOLDOWN_MS = 180_000L // At most 1 interstitial per ~3 minutes
    private var lastInterstitialShownTimeMillis: Long = 0L
    private var lastAnyAdClosedTimeMillis: Long = 0L

    var isShowingAd: Boolean = false
        private set

    private fun setAdShowingState(showing: Boolean) {
        isShowingAd = showing
        isAdShowing = showing
        _isShowingAdFlow.value = showing
    }

    fun initialize(context: Context, onInitComplete: (() -> Unit)? = null) {
        if (isInitialized) {
            onInitComplete?.invoke()
            return
        }

        Thread {
            try {
                val reqConfig = RequestConfiguration.Builder()
                    .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
                    .build()
                MobileAds.setRequestConfiguration(reqConfig)

                MobileAds.initialize(context.applicationContext) { initStatus ->
                    isInitialized = true
                    Log.d(TAG, "AdMob MobileAds initialized successfully: ${initStatus.adapterStatusMap}")

                    Log.d(TAG, "AdMob MobileAds initialized successfully (lazy on-demand loading enabled)")

                    mainHandler.post {
                        onInitComplete?.invoke()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing MobileAds", e)
                lastAppOpenStatus = "Init error: ${e.localizedMessage}"
                mainHandler.post {
                    onInitComplete?.invoke()
                }
            }
        }.start()
    }

    // =========================================================================
    // 1. APP OPEN AD
    // =========================================================================
    fun loadAppOpenAd(context: Context, isFallback: Boolean = false) {
        if (appOpenAd != null || isAppOpenLoading) return
        isAppOpenLoading = true

        // Pass 18: debuggable builds go straight to the Google TEST units;
        // release builds always use production (see isDebuggable doc). The
        // isFallback parameter is retained for call-site compatibility.
        val useTestUnits = isDebuggable(context)
        val adUnitId = if (useTestUnits) TEST_APP_OPEN_ID else PROD_APP_OPEN_ID
        lastAppOpenStatus = "Loading ($adUnitId)..."
        Log.d(TAG, "Loading App Open Ad using ID: $adUnitId")

        try {
            val request = AdRequest.Builder().build()
            AppOpenAd.load(
                context,
                adUnitId,
                request,
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        isAppOpenLoading = false
                        appOpenAd = ad
                        // Pass 30 (audit A2): stamp the load so a stale
                        // cached ad can be discarded in showAppOpenAd().
                        appOpenLoadedTimeMillis = System.currentTimeMillis()
                        lastAppOpenStatus = "Ready (${if (useTestUnits) "Test" else "Live"})"
                        Log.d(TAG, "App Open Ad loaded successfully ($adUnitId)")

                        val waiter = appOpenWaitCallback
                        appOpenWaitCallback = null
                        waiter?.invoke()
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isAppOpenLoading = false
                        appOpenAd = null
                        lastAppOpenStatus = "Failed: ${error.code} (${error.message})"
                        Log.w(TAG, "App Open Ad failed ($adUnitId): code=${error.code}, message=${error.message}")
                        // Pass 18: no recursive fallback any more — debug
                        // builds already requested the test unit first.
                        // Error 3 here is plain no-fill; always release the
                        // waiter so the splash flow never hangs.
                        val waiter = appOpenWaitCallback
                        appOpenWaitCallback = null
                        waiter?.invoke()
                    }
                }
            )
        } catch (t: Throwable) {
            isAppOpenLoading = false
            Log.w(TAG, "App Open Ad load exception", t)
            val waiter = appOpenWaitCallback
            appOpenWaitCallback = null
            waiter?.invoke()
        }
    }

    /**
     * Shows the App Open ad. If the ad is still loading, waits up to timeoutMillis before
     * giving up and proceeding to avoid hanging the splash screen.
     */
    fun showAppOpenAd(
        activity: Activity,
        timeoutMillis: Long = 3000L,
        onDismiss: () -> Unit = {}
    ) {
        if (isShowingAd) {
            onDismiss()
            return
        }

        // Pass 30 (audit A1): 4-hour show cooldown — proceed via the
        // normal dismiss path instead of showing another app-open ad.
        val nowMillis = System.currentTimeMillis()
        if (lastAppOpenShownTimeMillis > 0L &&
            nowMillis - lastAppOpenShownTimeMillis < APP_OPEN_COOLDOWN_MS
        ) {
            Log.d(TAG, "App Open Ad skipped: inside 4h cooldown")
            onDismiss()
            return
        }

        val ad = appOpenAd
        if (ad != null) {
            // Pass 30 (audit A2): discard a cached ad older than 4h and
            // reload for next time; proceed without showing the stale ad.
            if (nowMillis - appOpenLoadedTimeMillis > APP_OPEN_CACHE_MAX_AGE_MS) {
                Log.d(TAG, "App Open Ad discarded: cached copy older than 4h")
                appOpenAd = null
                loadAppOpenAd(activity.applicationContext)
                onDismiss()
                return
            }
            displayAppOpenAd(activity, ad, onDismiss)
            return
        }

        if (isAppOpenLoading) {
            // Pass 30 (audit A3): appOpenWaitCallback is a single slot —
            // a second caller used to silently overwrite the first
            // caller's callback, stranding its splash flow. If a wait is
            // already pending, proceed immediately with the same
            // semantics the timeout path uses (continue without the ad).
            if (appOpenWaitCallback != null) {
                Log.d(TAG, "App Open Ad wait already pending; proceeding without waiting")
                onDismiss()
                return
            }
            Log.d(TAG, "App Open Ad still loading, waiting up to ${timeoutMillis}ms...")
            var hasTriggered = false

            val timeoutRunnable = Runnable {
                if (!hasTriggered) {
                    hasTriggered = true
                    appOpenWaitCallback = null
                    Log.d(TAG, "App Open Ad wait timed out, continuing")
                    onDismiss()
                }
            }
            mainHandler.postDelayed(timeoutRunnable, timeoutMillis)

            appOpenWaitCallback = {
                mainHandler.removeCallbacks(timeoutRunnable)
                if (!hasTriggered) {
                    hasTriggered = true
                    val loadedAd = appOpenAd
                    if (loadedAd != null) {
                        displayAppOpenAd(activity, loadedAd, onDismiss)
                    } else {
                        onDismiss()
                    }
                }
            }
        } else {
            // Not loading and not available, reload for next time and continue
            loadAppOpenAd(activity.applicationContext)
            onDismiss()
        }
    }

    private fun displayAppOpenAd(activity: Activity, ad: AppOpenAd, onDismiss: () -> Unit) {
        if (isShowingAd || activity.isFinishing || activity.isDestroyed) {
            onDismiss()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "App Open Ad dismissed")
                setAdShowingState(false)
                appOpenAd = null
                loadAppOpenAd(activity.applicationContext)
                onDismiss()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "App Open Ad failed to show: ${adError.message}")
                setAdShowingState(false)
                appOpenAd = null
                loadAppOpenAd(activity.applicationContext)
                onDismiss()
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "App Open Ad showing")
                // Pass 30 (audit A1): stamp the show for the 4h cooldown.
                lastAppOpenShownTimeMillis = System.currentTimeMillis()
                setAdShowingState(true)
            }
        }
        // Pass 40: mark the ad as showing synchronously. isShowingAd used to
        // flip only in onAdShowedFullScreenContent (async), so two rapid show
        // calls could both reach ad.show() on the same cached instance — the
        // second show fails and the first caller's onDismiss is lost when the
        // second callback registration overwrites the first.
        setAdShowingState(true)
        try {
            ad.show(activity)
        } catch (t: Throwable) {
            Log.w(TAG, "App Open Ad show exception", t)
            setAdShowingState(false)
            appOpenAd = null
            loadAppOpenAd(activity.applicationContext)
            onDismiss()
        }
    }

    // =========================================================================
    // 2. INTERSTITIAL AD (Game Over / Stage Clear)
    // =========================================================================
    fun loadInterstitialAd(context: Context, isFallback: Boolean = false) {
        if (interstitialAd != null || isInterstitialLoading) return
        isInterstitialLoading = true

        // Pass 18: debuggable builds go straight to the Google TEST units;
        // release builds always use production (see isDebuggable doc).
        val useTestUnits = isDebuggable(context)
        val adUnitId = if (useTestUnits) TEST_INTERSTITIAL_ID else PROD_INTERSTITIAL_ID
        lastInterstitialStatus = "Loading ($adUnitId)..."
        Log.d(TAG, "Loading Interstitial Ad using ID: $adUnitId")

        try {
            val request = AdRequest.Builder().build()
            InterstitialAd.load(
                context,
                adUnitId,
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        isInterstitialLoading = false
                        interstitialAd = ad
                        lastInterstitialStatus = "Ready (${if (useTestUnits) "Test" else "Live"})"
                        Log.d(TAG, "Interstitial Ad loaded ($adUnitId)")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isInterstitialLoading = false
                        interstitialAd = null
                        lastInterstitialStatus = "Failed: ${error.code} (${error.message})"
                        Log.w(TAG, "Interstitial Ad failed ($adUnitId): code=${error.code}, message=${error.message}")
                        // Pass 18: no recursive fallback — debug builds
                        // already requested the test unit first; error 3
                        // here is plain no-fill.
                    }
                }
            )
        } catch (t: Throwable) {
            isInterstitialLoading = false
            Log.w(TAG, "Interstitial Ad load exception", t)
        }
    }

    fun showInterstitialAd(activity: Activity, force: Boolean = false, onDismiss: () -> Unit = {}) {
        val now = System.currentTimeMillis()
        if (isShowingAd) {
            onDismiss()
            return
        }

        // At most 1 interstitial per ~3 minutes, and never right after another ad
        if (!force && (now - lastInterstitialShownTimeMillis < INTERSTITIAL_COOLDOWN_MS || now - lastAnyAdClosedTimeMillis < 60_000L)) {
            Log.d(TAG, "Skipping interstitial due to 3-min cooldown (${(now - lastInterstitialShownTimeMillis) / 1000}s elapsed)")
            onDismiss()
            return
        }

        if (activity.isFinishing || activity.isDestroyed) {
            onDismiss()
            return
        }

        val ad = interstitialAd
        if (ad != null) {
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    Log.d(TAG, "Interstitial Ad dismissed")
                    setAdShowingState(false)
                    lastAnyAdClosedTimeMillis = System.currentTimeMillis()
                    interstitialAd = null
                    loadInterstitialAd(activity.applicationContext)
                    onDismiss()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "Interstitial Ad failed to show: ${adError.message}")
                    setAdShowingState(false)
                    lastAnyAdClosedTimeMillis = System.currentTimeMillis()
                    interstitialAd = null
                    loadInterstitialAd(activity.applicationContext)
                    onDismiss()
                }

                override fun onAdShowedFullScreenContent() {
                    Log.d(TAG, "Interstitial Ad showing")
                    lastInterstitialShownTimeMillis = System.currentTimeMillis()
                    setAdShowingState(true)
                }
            }
            // Pass 40: mark showing synchronously (see displayAppOpenAd) so a
            // second rapid call hits the isShowingAd guard instead of
            // re-showing the same cached instance.
            setAdShowingState(true)
            try {
                ad.show(activity)
            } catch (t: Throwable) {
                Log.w(TAG, "Interstitial Ad show exception", t)
                setAdShowingState(false)
                lastAnyAdClosedTimeMillis = System.currentTimeMillis()
                interstitialAd = null
                loadInterstitialAd(activity.applicationContext)
                onDismiss()
            }
        } else {
            Log.d(TAG, "Interstitial Ad not ready, preloading for next occasion")
            loadInterstitialAd(activity.applicationContext)
            onDismiss()
        }
    }

    // =========================================================================
    // 3. REWARDED AD (Free Spin, Shop Rewards, Revives)
    // =========================================================================
    fun loadRewardedAd(
        context: Context,
        isFallback: Boolean = false,
        onLoaded: (() -> Unit)? = null
    ) {
        if (rewardedAd != null) {
            onLoaded?.invoke()
            return
        }
        if (isRewardedLoading) {
            // Pass 40: a load is already in flight — queue the callback so it
            // fires when the load resolves instead of right now, while the ad
            // is still null.
            if (onLoaded != null) rewardedLoadWaiters.add(onLoaded)
            return
        }
        isRewardedLoading = true

        // Pass 18: debuggable builds go straight to the Google TEST units;
        // release builds always use production (see isDebuggable doc).
        val useTestUnits = isDebuggable(context)
        val adUnitId = if (useTestUnits) TEST_REWARDED_ID else PROD_REWARDED_ID
        lastRewardedStatus = "Loading ($adUnitId)..."
        Log.d(TAG, "Loading Rewarded Ad using ID: $adUnitId")

        try {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                context,
                adUnitId,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        isRewardedLoading = false
                        rewardedAd = ad
                        lastRewardedStatus = "Ready (${if (useTestUnits) "Test" else "Live"})"
                        Log.d(TAG, "Rewarded Ad loaded successfully ($adUnitId)")
                        onLoaded?.invoke()
                        drainRewardedLoadWaiters()
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isRewardedLoading = false
                        rewardedAd = null
                        lastRewardedStatus = "Failed: ${error.code} (${error.message})"
                        Log.w(TAG, "Rewarded Ad failed ($adUnitId): code=${error.code}, message=${error.message}")
                        // Pass 18: no recursive fallback — debug builds
                        // already requested the test unit first; error 3
                        // here is plain no-fill. Always fire onLoaded so
                        // callers waiting on the load can proceed.
                        onLoaded?.invoke()
                        drainRewardedLoadWaiters()
                    }
                }
            )
        } catch (t: Throwable) {
            isRewardedLoading = false
            Log.w(TAG, "Rewarded Ad load exception", t)
            onLoaded?.invoke()
            drainRewardedLoadWaiters()
        }
    }

    fun isRewardedAdReady(): Boolean = rewardedAd != null

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: (RewardItem?) -> Unit,
        onDismiss: () -> Unit = {}
    ) {
        if (isShowingAd) {
            Toast.makeText(activity, "An ad is already displaying", Toast.LENGTH_SHORT).show()
            onDismiss()
            return
        }

        val ad = rewardedAd
        if (ad != null) {
            displayRewardedAd(activity, ad, onRewardEarned, onDismiss)
            return
        }

        // If ad is currently loading, show feedback and display once ready
        Toast.makeText(activity.applicationContext, "Loading reward ad, please wait...", Toast.LENGTH_SHORT).show()
        loadRewardedAd(activity.applicationContext) {
            if (activity.isFinishing || activity.isDestroyed) {
                onDismiss()
                return@loadRewardedAd
            }
            val freshAd = rewardedAd
            if (freshAd != null) {
                displayRewardedAd(activity, freshAd, onRewardEarned, onDismiss)
            } else {
                Toast.makeText(
                    activity.applicationContext,
                    "Ad is currently preparing. Please tap again in a moment!",
                    Toast.LENGTH_LONG
                ).show()
                onDismiss()
            }
        }
    }

    private fun displayRewardedAd(
        activity: Activity,
        ad: RewardedAd,
        onRewardEarned: (RewardItem?) -> Unit,
        onDismiss: () -> Unit
    ) {
        if (isShowingAd || activity.isFinishing || activity.isDestroyed) {
            onDismiss()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Rewarded Ad dismissed")
                setAdShowingState(false)
                rewardedAd = null
                loadRewardedAd(activity.applicationContext)
                onDismiss()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Rewarded Ad failed to show: ${adError.message}")
                setAdShowingState(false)
                rewardedAd = null
                loadRewardedAd(activity.applicationContext)
                Toast.makeText(activity, "Ad playback failed: ${adError.message}", Toast.LENGTH_SHORT).show()
                onDismiss()
            }

            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Rewarded Ad showing")
                setAdShowingState(true)
            }
        }

        // Pass 40: mark showing synchronously (see displayAppOpenAd) so a
        // second rapid tap hits the isShowingAd guard instead of re-showing
        // the same cached instance.
        setAdShowingState(true)
        try {
            ad.show(activity) { rewardItem ->
                Log.d(TAG, "User rewarded: ${rewardItem.amount} ${rewardItem.type}")
                onRewardEarned(rewardItem)
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Rewarded Ad show exception", t)
            setAdShowingState(false)
            rewardedAd = null
            loadRewardedAd(activity.applicationContext)
            Toast.makeText(activity, "Ad playback failed. Please try again!", Toast.LENGTH_SHORT).show()
            onDismiss()
        }
    }
}
