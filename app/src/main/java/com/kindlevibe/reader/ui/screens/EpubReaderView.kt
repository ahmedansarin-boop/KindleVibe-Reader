package com.kindlevibe.reader.ui.screens

import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.FragmentContainerView
import org.readium.r2.navigator.epub.EpubDefaults
import org.readium.r2.navigator.epub.EpubNavigatorFactory
import org.readium.r2.navigator.epub.EpubNavigatorFragment
import org.readium.r2.navigator.epub.EpubPreferences
import org.readium.r2.navigator.input.InputListener
import org.readium.r2.navigator.input.TapEvent
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.publication.Publication

/**
 * Hosts Readium's [EpubNavigatorFragment] inside Compose with edge-tap page turns
 * and Compose-lifecycle-bound locator observation.
 */
@Composable
fun EpubReaderView(
    publication: Publication,
    initialLocator: Locator?,
    preferences: EpubPreferences,
    onLocatorChanged: (Locator) -> Unit,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activity = LocalContext.current as FragmentActivity
    val fragmentManager = activity.supportFragmentManager
    val containerId = remember { View.generateViewId() }
    val navigatorState = remember { mutableStateOf<EpubNavigatorFragment?>(null) }

    LaunchedEffect(preferences, navigatorState.value) {
        navigatorState.value?.submitPreferences(preferences)
    }

    LaunchedEffect(navigatorState.value) {
        val navigator = navigatorState.value ?: return@LaunchedEffect
        navigator.currentLocator.collect { location ->
            onLocatorChanged(location)
        }
    }

    AndroidView(
        factory = { ctx ->
            FragmentContainerView(ctx).apply {
                id = containerId
                setOnTouchListener { v, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN,
                        MotionEvent.ACTION_MOVE ->
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        MotionEvent.ACTION_UP,
                        MotionEvent.ACTION_CANCEL ->
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                    false
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { _ ->
        val existingFragment = fragmentManager.findFragmentByTag("epub_navigator")
        val existingNavigator = existingFragment as? EpubNavigatorFragment

        if (
            existingNavigator != null &&
            existingNavigator.isAdded &&
            !existingNavigator.isDetached &&
            existingNavigator.view != null &&
            existingNavigator.id == containerId
        ) {
            navigatorState.value = existingNavigator
            return@AndroidView
        }

        if (existingFragment != null) {
            fragmentManager.beginTransaction()
                .remove(existingFragment)
                .commitNow()
        }

        val navigatorFactory = EpubNavigatorFactory(
            publication = publication,
            configuration = EpubNavigatorFactory.Configuration(
                defaults = EpubDefaults(
                    scroll = false,
                    pageMargins = 1.0
                )
            )
        )

        fragmentManager.fragmentFactory = navigatorFactory.createFragmentFactory(
            initialLocator = initialLocator,
            initialPreferences = preferences,
            listener = null
        )

        val fragment = fragmentManager.fragmentFactory
            .instantiate(
                ClassLoader.getSystemClassLoader(),
                EpubNavigatorFragment::class.java.name
            ) as EpubNavigatorFragment

        fragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(containerId, fragment, "epub_navigator")
            .commitNow()

        navigatorState.value = fragment

        try {
            fragment.addInputListener(
                object : InputListener {
                    override fun onTap(event: TapEvent): Boolean {
                        val width = activity.window.decorView.width.toFloat()
                        return when {
                            event.point.x < width * 0.30f -> {
                                fragment.goBackward(animated = true)
                                true
                            }
                            event.point.x > width * 0.70f -> {
                                fragment.goForward(animated = true)
                                true
                            }
                            else -> {
                                onTap()
                                true
                            }
                        }
                    }
                }
            )
        } catch (_: Exception) {
            // Tap zones via overlay toggle only if API unavailable
        }
    }
}
