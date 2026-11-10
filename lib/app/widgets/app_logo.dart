import 'dart:math' as math;

import 'package:flutter/material.dart';

/// The Sprout Ring mark (a power ring with a sprout growing out of it),
/// without the app-icon tile. Same shapes as store_listing/src/logo.svg; in
/// light mode the greens are darker so the mark reads on light surfaces.
class AppLogo extends StatelessWidget {
  const AppLogo({super.key, required this.size});

  final double size;

  @override
  Widget build(BuildContext context) {
    final dark = Theme.of(context).brightness == Brightness.dark;
    return CustomPaint(
      size: Size.square(size),
      painter: dark
          ? const _SproutRingPainter(
              ring: [Color(0xFFCFE3B0), Color(0xFF88A170)],
              stem: Color(0xFFCFE3B0),
              leftLeaf: Color(0xFF9CB080),
              rightLeaf: Color(0xFFCFE3B0),
            )
          : const _SproutRingPainter(
              ring: [Color(0xFF618764), Color(0xFF2B5748)],
              stem: Color(0xFF618764),
              leftLeaf: Color(0xFF9CB080),
              rightLeaf: Color(0xFF618764),
            ),
    );
  }
}

class _SproutRingPainter extends CustomPainter {
  const _SproutRingPainter({
    required this.ring,
    required this.stem,
    required this.leftLeaf,
    required this.rightLeaf,
  });

  /// Gradient of the ring, top left to bottom right.
  final List<Color> ring;
  final Color stem;
  final Color leftLeaf;
  final Color rightLeaf;

  @override
  void paint(Canvas canvas, Size size) {
    // Work in the SVG's 100-unit space: the mark spans y 15..87, centred on (50, 51).
    canvas
      ..translate(size.width / 2, size.height / 2)
      ..scale(size.shortestSide / 76)
      ..translate(-50, -51);

    // Ring: radius 26 around (50, 57), open 60° at the top for the sprout.
    final ringRect = Rect.fromCircle(center: const Offset(50, 57), radius: 26);
    canvas.drawArc(
      ringRect,
      -math.pi / 3, // starts right of the gap...
      math.pi * 5 / 3, // ...and runs clockwise round to its left side
      false,
      Paint()
        ..style = PaintingStyle.stroke
        ..strokeWidth = 8
        ..strokeCap = StrokeCap.round
        ..shader = LinearGradient(
          colors: ring,
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
        ).createShader(ringRect),
    );
    canvas
      ..drawLine(
        const Offset(50, 58),
        const Offset(50, 34),
        Paint()
          ..color = stem
          ..strokeWidth = 4.5
          ..strokeCap = StrokeCap.round,
      )
      ..drawPath(
        Path()
          ..moveTo(50, 38)
          ..cubicTo(41, 38, 34, 32, 33, 22)
          ..cubicTo(42, 22, 49, 28, 50, 38)
          ..close(),
        Paint()..color = leftLeaf,
      )
      ..drawPath(
        Path()
          ..moveTo(50, 33)
          ..cubicTo(51, 22, 58, 15, 69, 15)
          ..cubicTo(68, 26, 61, 33, 50, 33)
          ..close(),
        Paint()..color = rightLeaf,
      );
  }

  @override
  bool shouldRepaint(_SproutRingPainter old) =>
      old.ring != ring ||
      old.stem != stem ||
      old.leftLeaf != leftLeaf ||
      old.rightLeaf != rightLeaf;
}
