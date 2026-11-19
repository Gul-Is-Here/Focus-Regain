import 'package:flutter/material.dart';
import 'package:get/get.dart';

import '../../data/repositories/app_icon_cache.dart';
import '../theme/app_colors.dart';

class AppIcon extends StatelessWidget {
  const AppIcon(
    this.packageName, {
    super.key,
    this.size = 40,
    this.locked = false,
  });

  final String packageName;
  final double size;

  /// Adds a lock badge: the app has a blocking rule.
  final bool locked;

  @override
  Widget build(BuildContext context) {
    final cache = Get.find<AppIconCache>()..ensure(packageName);
    final icon = SizedBox.square(
      dimension: size,
      child: Obx(() {
        final icon = cache.icons[packageName];
        return icon == null
            ? const Icon(Icons.apps)
            : Image.memory(icon, gaplessPlayback: true);
      }),
    );
    if (!locked) return icon;
    final scheme = Theme.of(context).colorScheme;
    final badge = size * 0.45;
    return Stack(
      clipBehavior: Clip.none,
      children: [
        icon,
        Positioned(
          right: -badge * 0.25,
          bottom: -badge * 0.25,
          child: Container(
            width: badge,
            height: badge,
            decoration: BoxDecoration(
              color: AppColors.pick(AppColors.coral, scheme.brightness),
              shape: BoxShape.circle,
              // A ring in the page colour separates the badge from the icon.
              border: Border.all(color: scheme.surface, width: 2),
            ),
            child: Icon(
              Icons.lock_rounded,
              size: badge * 0.55,
              color: Colors.white,
              semanticLabel: 'Blocked',
            ),
          ),
        ),
      ],
    );
  }
}
