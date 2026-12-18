package com.flixtv.androidtv

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

object AdBlockEngine {

    private val blockedHosts = setOf(
        "dvwztnx4ab3fl.cloudfront.net",
        "desiboobs.xyz",
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "adsterra.com",
        "monetag.com",
        "hilltopads.net",
        "acscdn.com",
        "exoclick.com",
        "juicyads.com",
        "trafficjunky.net",
        "onclickalgo.com",
        "richpush.co",
        "pushengage.com",
        "yandex.ru",
        "mc.yandex.ru",
        "histats.com",
        "amung.us"
    )

    private val allowedNavigationHosts = setOf(
        "myflixbd.net",
        "myflixbd.to",
        "play.watchcdn1.space",
        "watchcdn1.space"
    )

    private val adPathKeywords = listOf(
        "/ads/", "/adserver", "popunder", "clickunder", "banner_ad",
        "exosrv", "tsyndicate", "tzwvd=", "ad-delivery", "pagead/"
    )

    fun shouldBlockRequest(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false

        if (blockedHosts.any { host == it || host.endsWith(".$it") }) {
            return true
        }
        val lowerUrl = url.lowercase()
        return adPathKeywords.any { lowerUrl.contains(it) }
    }

    fun isNavigationAllowed(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        val host = uri.host?.lowercase() ?: return false

        if (shouldBlockRequest(url)) return false
        return allowedNavigationHosts.any { host == it || host.endsWith(".$it") }
    }

    fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            ByteArrayInputStream(ByteArray(0))
        )
    }

    const val INJECTED_AD_SHIELD_JS: String = """
        (function() {
          if (window.__flixTvShieldLoaded) return;
          window.__flixTvShieldLoaded = true;

          // 1. Kill popups and external redirects
          window.open = function() { return null; };
          document.querySelectorAll('a[target="_blank"]').forEach(function(a) {
            a.removeAttribute('target');
          });

          // 2. Auto-skip portal page on myflixbd.net -> active mirror
          if (location.hostname.indexOf('myflixbd.net') !== -1) {
            var mirror = document.querySelector('a[href*="myflixbd.to"], a[href*="myflixbd."]');
            if (mirror && mirror.href && mirror.href.indexOf('myflixbd.net') === -1) {
              location.replace(mirror.href);
              return;
            }
          }

          // 3. Hydrate LiteSpeed lazy-loaded posters and video iframes immediately
          function hydrateMedia() {
            document.querySelectorAll('iframe[data-litespeed-src], iframe[data-src]').forEach(function(el) {
              var realSrc = el.getAttribute('data-litespeed-src') || el.getAttribute('data-src');
              if (realSrc && (!el.src || el.src === 'about:blank')) {
                el.src = realSrc;
              }
            });
            document.querySelectorAll('img[data-src], img[data-lazy-src]').forEach(function(img) {
              var realImg = img.getAttribute('data-src') || img.getAttribute('data-lazy-src');
              if (realImg && img.src !== realImg) {
                img.src = realImg;
              }
            });
          }

          // 4. Strip transparent click-jacking overlays and ad banners
          function cleanOverlays() {
            document.querySelectorAll('ins.adsbygoogle, [id*="ad_"], [class*="ad-banner"], a[href*="desiboobs"], a[href*="cloudfront"]').forEach(function(el) {
              el.remove();
            });
            document.querySelectorAll('div, section').forEach(function(el) {
              var style = window.getComputedStyle(el);
              if (style.position === 'fixed' && parseInt(style.zIndex || '0', 10) > 9999 && el.querySelectorAll('video, iframe').length === 0) {
                var rect = el.getBoundingClientRect();
                if (rect.width > window.innerWidth * 0.8 && rect.height > window.innerHeight * 0.8 && el.innerText.trim().length < 20) {
                  el.remove();
                }
              }
            });
            hydrateMedia();
          }

          cleanOverlays();
          setInterval(cleanOverlays, 1200);
        })();
    """
}
