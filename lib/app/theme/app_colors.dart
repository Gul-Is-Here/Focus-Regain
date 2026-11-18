import 'package:flutter/material.dart';

/// Dark mode (the default) is near-black with glass cards: background
/// #0A0A0A, surface #161616, lime #D4FF3F for calls to action (black text on
/// it), violet #7C7CFF as the second accent, red #FF5C5C for blocks and
/// errors, text #FAFAFA / #8A8A8A. Light mode uses the same hues, deepened
/// where they are text on white.
abstract final class AppColors {
  static const seed = violetAccent;

  // The palette.
  static const lime = Color(0xFFD4FF3F);
  static const violetAccent = Color(0xFF7C7CFF);
  static const block = Color(0xFFFF5C5C);
  static const background = Color(0xFF0A0A0A);
  static const card = Color(0xFF161616);
  static const text = Color(0xFFFAFAFA);
  static const textMuted = Color(0xFF8A8A8A);

  /// Lime a step darker: the far end of lime gradients, still 13:1 with
  /// [onLime] text.
  static const limeDeep = Color(0xFFB8E02E);

  /// Lime for glows, switch tracks and progress fills.
  static const limeDim = Color(0xFF9FC22A);

  /// A dark lime-tinted surface for highlights behind content.
  static const limeContainer = Color(0xFF1F2610);

  /// Text and icons on lime (black, as the palette asks).
  static const onLime = Color(0xFF000000);

  /// Filled call to action.
  static const accentGradient = [lime, limeDeep];

  // Dark
  static const primary = lime;
  static const onPrimary = onLime;
  static const primaryContainer = limeDim;
  static const onPrimaryContainer = onLime;
  static const secondary = violetAccent;
  static const onSecondary = Color(0xFF000000);
  static const secondaryContainer = Color(0xFF24244A);
  static const onSecondaryContainer = Color(0xFFDCDCFF);
  static const tertiary = Color(0xFFFF8A8A);
  static const tertiaryContainer = block;
  static const error = block;
  static const surface = background;
  static const onSurface = text;
  static const onSurfaceVariant = textMuted;
  static const outline = Color(0xFF6B6B6B);
  static const outlineVariant = Color(0xFF2A2A2A);
  static const surfaceContainerLowest = Color(0xFF111111);
  static const surfaceContainerLow = card;
  static const surfaceContainer = Color(0xFF1C1C1C);
  static const surfaceContainerHigh = Color(0xFF232323);
  static const surfaceContainerHighest = Color(0xFF2B2B2B);
  static const inverseSurface = text;
  static const inversePrimary = Color(0xFF4D6B00);

  // Light: same hues on near-white. Lime can't be text on white, so accent
  // text uses olive (6.4:1) and violet deepens to 6.1:1; lime stays the
  // button fill with black text.
  static const primaryLight = Color(0xFF4D6B00);
  static const secondaryLight = Color(0xFF4B4BD8);
  static const surfaceLight = Color(0xFFF7F7F5);
  static const cardLight = Color(0xFFFFFFFF);
  static const surfaceContainerLight = Color(0xFFEFEFEC);
  static const surfaceContainerHighLight = Color(0xFFE7E7E3);
  static const surfaceContainerHighestLight = Color(0xFFDFDFDA);
  static const onSurfaceLight = Color(0xFF0A0A0A);
  static const onSurfaceVariantLight = Color(0xFF5C5C5C);
  static const outlineLight = Color(0xFF767676);
  static const outlineVariantLight = Color(0xFFD4D4D0);

  // Accents as [dark, light] pairs. Progress and "on" states are lime
  // (emerald, mint), identity accents are violet (blue, indigo, violet), and
  // coral means blocked or over target. Light variants keep 4.5:1 on white.
  static const coral = [block, Color(0xFFD92D2D)];
  static const coralDeep = [Color(0xFFFF3D3D), Color(0xFFB91C1C)];
  static const coralSoft = [Color(0xFFFF8A7A), Color(0xFFE5484D)];
  static const amber = [Color(0xFFFFB020), Color(0xFFB45309)];
  static const emerald = [lime, primaryLight];
  static const mint = [lime, primaryLight];
  static const blue = [violetAccent, secondaryLight];
  static const indigo = [violetAccent, secondaryLight];
  static const violet = [violetAccent, secondaryLight];

  /// Picks the dark or light variant of a status accent.
  static Color pick(List<Color> pair, Brightness brightness) =>
      brightness == Brightness.dark ? pair[0] : pair[1];
}
