import 'package:flutter/material.dart';
import 'package:get/get.dart';

import '../../app/theme/app_colors.dart';
import '../../app/widgets/app_logo.dart';

/// Picks up from the native launch screen (same mark in the same dark circle),
/// plays a short intro, then replaces itself with [next].
class SplashView extends StatefulWidget {
  const SplashView({super.key, required this.next});

  /// The route to open afterwards (log in, onboarding, permissions or tabs).
  final String next;

  @override
  State<SplashView> createState() => _SplashViewState();
}

class _SplashViewState extends State<SplashView>
    with SingleTickerProviderStateMixin {
  late final _intro = AnimationController(
    vsync: this,
    duration: const Duration(milliseconds: 1300),
  );

  // The mark settles first, the glow and the name follow.
  late final _mark = CurvedAnimation(
    parent: _intro,
    curve: const Interval(0, 0.45, curve: Curves.easeOutBack),
  );
  late final _glow = CurvedAnimation(
    parent: _intro,
    curve: const Interval(0.2, 0.7, curve: Curves.easeOut),
  );
  late final _name = CurvedAnimation(
    parent: _intro,
    curve: const Interval(0.4, 0.85, curve: Curves.easeOutCubic),
  );

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if (_intro.isAnimating || _intro.isCompleted) return;
    // "Remove animations" in system settings: skip straight to the end.
    if (MediaQuery.disableAnimationsOf(context)) _intro.value = 1;
    _intro.forward().whenComplete(() {
      if (mounted) Get.offAllNamed(widget.next);
    });
  }

  @override
  void dispose() {
    _intro.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Scaffold(
      // Always the dark launch colours, so the hand-off from the native
      // screen has no flash even in light mode.
      backgroundColor: AppColors.background,
      body: Center(
        child: AnimatedBuilder(
          animation: _intro,
          builder: (context, _) => Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Transform.scale(
                scale: 0.9 + 0.1 * _mark.value,
                child: Container(
                  // Android 12+ draws the mark in a 160 dp circle: match it.
                  width: 160,
                  height: 160,
                  decoration: BoxDecoration(
                    color: AppColors.card,
                    shape: BoxShape.circle,
                    border: Border.all(
                      color: AppColors.lime.withValues(
                        alpha: 0.5 * _glow.value,
                      ),
                      width: 1.5,
                    ),
                    boxShadow: [
                      BoxShadow(
                        color: AppColors.lime.withValues(
                          alpha: 0.28 * _glow.value,
                        ),
                        blurRadius: 48,
                        spreadRadius: 2,
                      ),
                    ],
                  ),
                  alignment: Alignment.center,
                  // The dark-theme mark, as on the native screen.
                  child: Theme(
                    data: ThemeData(brightness: Brightness.dark),
                    child: const AppLogo(size: 110),
                  ),
                ),
              ),
              const SizedBox(height: 28),
              Opacity(
                opacity: _name.value,
                child: Transform.translate(
                  offset: Offset(0, 12 * (1 - _name.value)),
                  child: Column(
                    children: [
                      Text(
                        'Regain Focus',
                        style: theme.textTheme.headlineMedium?.copyWith(
                          color: AppColors.text,
                          fontWeight: FontWeight.w800,
                        ),
                      ),
                      const SizedBox(height: 6),
                      Text(
                        'Take back your time',
                        style: theme.textTheme.bodyLarge?.copyWith(
                          color: AppColors.textMuted,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
