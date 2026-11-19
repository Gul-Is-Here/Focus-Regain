import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:get/get.dart';
import 'package:in_app_update/in_app_update.dart';

/// Google Play in-app updates: a newer version downloads in the background
/// while the app stays usable, then a snackbar offers a restart to install it.
/// Android only, and only for installs from Play: debug and sideloaded builds
/// get an error from Play, which is ignored.
abstract final class AppUpdate {
  static Future<void> check() async {
    if (defaultTargetPlatform != TargetPlatform.android) return;
    try {
      final info = await InAppUpdate.checkForUpdate();
      // Downloaded on an earlier run but never installed.
      if (info.installStatus == InstallStatus.downloaded) {
        return _offerRestart();
      }
      if (info.updateAvailability != UpdateAvailability.updateAvailable ||
          !info.flexibleUpdateAllowed) {
        return;
      }
      // Play asks the user first; completes once the download has finished.
      if (await InAppUpdate.startFlexibleUpdate() == AppUpdateResult.success) {
        _offerRestart();
      }
    } on Exception catch (e) {
      debugPrint('In-app update: $e');
    }
  }

  static void _offerRestart() {
    Get.snackbar(
      'Update ready',
      'Restart Regain Focus to finish updating.',
      duration: const Duration(minutes: 5),
      isDismissible: true,
      mainButton: TextButton(
        onPressed: () => InAppUpdate.completeFlexibleUpdate().catchError(
          (Object e) => debugPrint('In-app update: $e'),
        ),
        child: const Text('Restart'),
      ),
    );
  }
}
