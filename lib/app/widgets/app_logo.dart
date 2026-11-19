import 'package:flutter/material.dart';

/// The focus-frame mark (lime corner brackets around a violet eye) from
/// assets/icon/focus_logo.png. On light surfaces the lime would wash out, so
/// it brings its own dark tile there: the full app icon.
class AppLogo extends StatelessWidget {
  const AppLogo({super.key, required this.size});

  final double size;

  @override
  Widget build(BuildContext context) {
    if (Theme.of(context).brightness == Brightness.dark) {
      return Image.asset(
        'assets/icon/focus_mark.png',
        width: size,
        height: size,
        excludeFromSemantics: true,
      );
    }
    return ClipRRect(
      borderRadius: BorderRadius.circular(size * 0.22),
      child: Image.asset(
        'assets/icon/focus_logo.png',
        width: size,
        height: size,
        excludeFromSemantics: true,
      ),
    );
  }
}
