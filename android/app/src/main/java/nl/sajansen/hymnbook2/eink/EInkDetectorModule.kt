package nl.sajansen.hymnbook2.eink

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import com.facebook.react.bridge.Promise
import com.facebook.react.bridge.ReactApplicationContext
import com.facebook.react.bridge.ReactContextBaseJavaModule
import com.facebook.react.bridge.ReactMethod

class EInkDetectorModule(private val reactContext: ReactApplicationContext) :
  ReactContextBaseJavaModule(reactContext) {

  private val detectedEInk: Boolean by lazy { detectEInkDisplay() }

  override fun getName(): String = "EInkDetector"

  override fun getConstants(): Map<String, Any> = mapOf(
    "isEInk" to detectedEInk
  )

  @ReactMethod
  fun isEInkDisplay(promise: Promise) {
    try {
      promise.resolve(detectedEInk)
    } catch (e: Exception) {
      promise.reject("E_INK_DETECTION_ERROR", e)
    }
  }

  private fun detectEInkDisplay(): Boolean {
    if (hasEInkFrameworkClasses()) return true
    if (hasEInkSystemProperties()) return true
    if (isKnownEInkDevice()) return true
    if (isLowRefreshRateDisplay()) return true
    return false
  }

  private fun hasEInkFrameworkClasses(): Boolean {
    val knownClasses = listOf(
      "com.onyx.android.sdk.api.device.epd.EpdController",
      "android.onyx.hardware.DeviceController",
      "com.bigme.android.sdk.util.EpdUtils",
      "com.boyue.eink.EinkManager",
      "com.meebook.eink.EinkManager",
      "android.hardware.epd.EpdManager",
      "com.eink.epd.EpdManager",
    )

    return knownClasses.any { className ->
      try {
        Class.forName(className)
        true
      } catch (_: ClassNotFoundException) {
        false
      } catch (_: Throwable) {
        false
      }
    }
  }

  private fun hasEInkSystemProperties(): Boolean {
    val propertyKeys = listOf(
      "ro.vendor.epd",
      "ro.epd.type",
      "sys.eink.mode",
      "persist.sys.epd.mode",
      "ro.product.epd",
    )

    return try {
      val systemProperties = Class.forName("android.os.SystemProperties")
      val getMethod = systemProperties.getMethod("get", String::class.java, String::class.java)
      propertyKeys.any { key ->
        val value = (getMethod.invoke(null, key, "") as? String)?.trim()?.lowercase() ?: ""
        value.isNotEmpty() && value != "0" && value != "false" && value != "none"
      }
    } catch (_: Throwable) {
      false
    }
  }

  private fun isKnownEInkDevice(): Boolean {
    val manufacturer = Build.MANUFACTURER.lowercase()
    val brand = Build.BRAND.lowercase()
    val model = Build.MODEL.lowercase()
    val device = Build.DEVICE.lowercase()
    val product = Build.PRODUCT.lowercase()

    val fields = listOf(manufacturer, brand, model, device, product)
    val dedicatedTokens = listOf(
      "onyx",
      "boox",
      "bigme",
      "boyue",
      "likebook",
      "meebook",
      "supernote",
      "ratta",
      "tolino",
      "mudita",
      "dasung",
      "ireader",
      "hanvon",
      "pocketbook",
    )

    if (dedicatedTokens.any { token -> fields.any { it.contains(token) } }) {
      return true
    }

    if (manufacturer.contains("minimal") || brand.contains("minimal")) {
      if (model.contains("mp01") || model.contains("minimal")) return true
    }

    if (manufacturer.contains("hisense") || brand.contains("hisense")) {
      val hisenseEInkModels = listOf("a5", "a6", "a7", "a9", "hi reader", "touch", "hlte")
      if (hisenseEInkModels.any { token -> model.contains(token) || device.contains(token) || product.contains(token) }) {
        return true
      }
    }

    return false
  }

  private fun isLowRefreshRateDisplay(): Boolean {
    return try {
      val displayManager = reactContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        ?: return false
      val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY) ?: return false
      val refreshRate = display.refreshRate
      if (refreshRate <= 0f || refreshRate > 15.0f) {
        return false
      }

      val modes = display.supportedModes
      if (modes.isEmpty()) return true
      modes.all { it.refreshRate <= 20.0f }
    } catch (_: Throwable) {
      false
    }
  }
}
