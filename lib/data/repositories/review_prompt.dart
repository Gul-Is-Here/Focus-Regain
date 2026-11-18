import 'package:get/get.dart';
import 'package:in_app_review/in_app_review.dart';

import 'settings_repository.dart';

/// Asks for a store rating once, after a week-long streak: a good moment,
/// when the app has clearly helped. The store decides whether to show it.
class ReviewPrompt {
  ReviewPrompt(
    this._settings, [
    Future<void> Function()? request,
    Future<void> Function()? openStore,
  ]) : _request = request ?? _askStore,
       _openStore = openStore ?? InAppReview.instance.openStoreListing;

  static const streakDays = 7;

  final SettingsRepository _settings;
  final Future<void> Function() _request;
  final Future<void> Function() _openStore;

  /// "Rate Regain Focus" in Settings. A button opens the store page: the
  /// in-app sheet has a quota and may silently not appear when tapped.
  Future<void> rate() async {
    await _settings.setReviewAsked(); // Rated by choice: don't ask later.
    try {
      await _openStore();
    } on Exception {
      Get.snackbar(
        "Couldn't open the store",
        'Search for Regain Focus in Google Play to leave a rating.',
      );
    }
  }

  Future<void> onStreak(int days) async {
    if (days < streakDays || _settings.reviewAsked) return;
    // Marked first: the store gives no answer, and asking twice would nag.
    await _settings.setReviewAsked();
    try {
      await _request();
    } on Exception {
      // No store on this device (e.g. a sideloaded build): nothing to do.
    }
  }

  static Future<void> _askStore() async {
    final review = InAppReview.instance;
    if (await review.isAvailable()) await review.requestReview();
  }
}
