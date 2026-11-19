import 'dart:async';

import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:get/get.dart';
import 'package:google_mobile_ads/google_mobile_ads.dart';

/// AdMob: Google's consent message first (required in the EEA and UK), then
/// the SDK. Android only for now; iOS has no AdMob app yet.
abstract final class Ads {
  // Debug builds use Google's test banner: clicks on live ads by the
  // developer count as invalid traffic.
  static const _testBanner = 'ca-app-pub-3940256099942544/9214589741';

  /// "Banner Ads 1": Dashboard.
  static const dashboardBanner = kDebugMode
      ? _testBanner
      : 'ca-app-pub-2744970719381152/7358918054';

  /// "Banner Ads 2": Focus tab, only while no session runs.
  static const focusBanner = kDebugMode
      ? _testBanner
      : 'ca-app-pub-2744970719381152/2371536447';

  /// True once consent allows ads and the SDK is up. Stays false in tests,
  /// where main() never runs.
  static final ready = false.obs;

  /// Settings shows "Ad privacy choices" when the consent message applies.
  static final privacyOptionsRequired = false.obs;

  /// From main(), after the first frame: the consent form needs a screen.
  static Future<void> start() async {
    if (defaultTargetPlatform != TargetPlatform.android) return;
    final updated = Completer<void>();
    ConsentInformation.instance.requestConsentInfoUpdate(
      ConsentRequestParameters(),
      () => ConsentForm.loadAndShowConsentFormIfRequired(
        (_) => updated.complete(),
      ),
      // Offline or misconfigured: earlier consent may still allow ads.
      (_) => updated.complete(),
    );
    await updated.future;
    privacyOptionsRequired.value =
        await ConsentInformation.instance
            .getPrivacyOptionsRequirementStatus() ==
        PrivacyOptionsRequirementStatus.required;
    if (!await ConsentInformation.instance.canRequestAds()) return;
    await MobileAds.instance.initialize();
    ready.value = true;
  }

  /// Lets the user change their ad consent (Settings).
  static Future<void> showPrivacyOptions() =>
      ConsentForm.showPrivacyOptionsForm((_) {});
}

/// One adaptive banner across the given width. Takes no space until an ad has
/// loaded, so nothing jumps under a finger mid-tap.
class AdBanner extends StatefulWidget {
  const AdBanner(this.unitId, {super.key});

  /// One of the ad units on [Ads].
  final String unitId;

  @override
  State<AdBanner> createState() => _AdBannerState();
}

class _AdBannerState extends State<AdBanner> {
  BannerAd? _ad;
  bool _loaded = false;

  /// Width of the column the banner sits in (not the screen: pages have margins).
  double? _width;
  late final Worker _whenReady;

  @override
  void initState() {
    super.initState();
    _whenReady = ever(Ads.ready, (_) => _load());
    if (Ads.ready.value) {
      WidgetsBinding.instance.addPostFrameCallback((_) => _load());
    }
  }

  Future<void> _load() async {
    final width = _width;
    if (!mounted || _ad != null || !Ads.ready.value || width == null) return;
    final size = await AdSize.getLargeAnchoredAdaptiveBannerAdSize(
      width.truncate(),
    );
    if (!mounted || size == null) return;
    _ad = BannerAd(
      adUnitId: widget.unitId,
      size: size,
      request: const AdRequest(),
      listener: BannerAdListener(
        onAdLoaded: (_) {
          if (mounted) setState(() => _loaded = true);
        },
        onAdFailedToLoad: (ad, _) {
          ad.dispose();
          _ad = null;
        },
      ),
    )..load();
  }

  @override
  void dispose() {
    _whenReady.dispose();
    _ad?.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return LayoutBuilder(
      builder: (context, constraints) {
        _width = constraints.maxWidth;
        return _banner();
      },
    );
  }

  Widget _banner() {
    final ad = _ad;
    if (!_loaded || ad == null) return const SizedBox.shrink();
    return Padding(
      padding: const EdgeInsets.only(bottom: 16),
      child: Center(
        child: SizedBox(
          width: ad.size.width.toDouble(),
          height: ad.size.height.toDouble(),
          child: AdWidget(ad: ad),
        ),
      ),
    );
  }
}
