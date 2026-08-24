import 'package:flutter/material.dart';

/// The Spectra design system, ported 1:1 from the Next.js console.
///
/// Every value here has a counterpart in `web/src/lib/palette.ts`,
/// `web/tailwind.config.ts` or `web/src/app/globals.css`. The point is that the
/// Flutter clients and the browser console are the *same* product, not two
/// interpretations of it — so radii, borders, letter-spacing and the type scale
/// are copied deliberately rather than approximated with Material defaults.
///
/// Tailwind reference for the numbers below:
///   rounded-md  6px   rounded-xl 12px   rounded-2xl 16px   rounded-full 999px
///   p-3 12   p-4 16   p-5 20   p-6 24
class Spectra {
  // ---- Dark: the instrument panel, and the product's default look ----
  static const voidBlack = Color(0xFF07070B);
  static const abyss = Color(0xFF0A0A0F);
  static const chrome = Color(0xFF0B0F17);
  static const surface = Color(0xFF141419);
  static const surfaceRaised = Color(0xFF1B1B22);
  static const surfaceSunken = Color(0xFF101014);
  static const edge = Color(0xFF26262F);
  static const edgeSoft = Color(0xFF1E1E26);
  static const cyan = Color(0xFF22E6FF);
  static const cyanDim = Color(0xFF0E7C8C);
  static const violet = Color(0xFF8B5CF6);
  static const violetDeep = Color(0xFF6D28D9);
  static const alert = Color(0xFFF87171);
  static const warn = Color(0xFFFBBF24);
  static const ok = Color(0xFF34D399);
  static const ink = Color(0xFFF4F6F8);
  static const inkSoft = Color(0xFF9AA3AE);
  static const inkFaint = Color(0xFF5F6773);
  static const inkOnAccent = Color(0xFF04141A);

  // ---- Light: same roles, deeper accents (neon on white is unreadable) ----
  static const lAbyss = Color(0xFFF6F8FA);
  static const lChrome = Color(0xFFFFFFFF);
  static const lSurface = Color(0xFFFFFFFF);
  static const lSurfaceRaised = Color(0xFFEFF2F6);
  static const lSurfaceSunken = Color(0xFFF3F6F9);
  static const lEdge = Color(0xFFD5DBE3);
  static const lEdgeSoft = Color(0xFFE6EAF0);
  static const lCyan = Color(0xFF07778A);
  static const lViolet = Color(0xFF6D28D9);
  static const lAlert = Color(0xFFC0323A);
  static const lWarn = Color(0xFF9A5B08);
  static const lOk = Color(0xFF0F7A55);
  static const lInk = Color(0xFF0D1117);
  static const lInkSoft = Color(0xFF48525F);
  static const lInkFaint = Color(0xFF6F7B8A);
  static const lInkOnAccent = Color(0xFFFFFFFF);
}

/// Semantic colours for the active theme, so a widget asks one question.
class SpectraColors {
  final Color ground, chrome, surface, surfaceRaised, surfaceSunken;
  final Color edge, edgeSoft;
  final Color cyan, violet, alert, warn, ok;
  final Color ink, inkSoft, inkFaint, onAccent;
  final List<Color> panelWash, accentSweep, pageWash;
  final bool isDark;

  const SpectraColors({
    required this.ground,
    required this.chrome,
    required this.surface,
    required this.surfaceRaised,
    required this.surfaceSunken,
    required this.edge,
    required this.edgeSoft,
    required this.cyan,
    required this.violet,
    required this.alert,
    required this.warn,
    required this.ok,
    required this.ink,
    required this.inkSoft,
    required this.inkFaint,
    required this.onAccent,
    required this.panelWash,
    required this.accentSweep,
    required this.pageWash,
    required this.isDark,
  });

  static const dark = SpectraColors(
    ground: Spectra.abyss,
    chrome: Spectra.chrome,
    surface: Spectra.surface,
    surfaceRaised: Spectra.surfaceRaised,
    surfaceSunken: Spectra.surfaceSunken,
    edge: Spectra.edge,
    edgeSoft: Spectra.edgeSoft,
    cyan: Spectra.cyan,
    violet: Spectra.violet,
    alert: Spectra.alert,
    warn: Spectra.warn,
    ok: Spectra.ok,
    ink: Spectra.ink,
    inkSoft: Spectra.inkSoft,
    inkFaint: Spectra.inkFaint,
    onAccent: Spectra.inkOnAccent,
    panelWash: [Color(0xFF17171F), Color(0xFF101016)],
    accentSweep: [Spectra.cyan, Spectra.violetDeep],
    pageWash: [Color(0xFF12101E), Spectra.abyss, Spectra.voidBlack],
    isDark: true,
  );

  static const light = SpectraColors(
    ground: Spectra.lAbyss,
    chrome: Spectra.lChrome,
    surface: Spectra.lSurface,
    surfaceRaised: Spectra.lSurfaceRaised,
    surfaceSunken: Spectra.lSurfaceSunken,
    edge: Spectra.lEdge,
    edgeSoft: Spectra.lEdgeSoft,
    cyan: Spectra.lCyan,
    violet: Spectra.lViolet,
    alert: Spectra.lAlert,
    warn: Spectra.lWarn,
    ok: Spectra.lOk,
    ink: Spectra.lInk,
    inkSoft: Spectra.lInkSoft,
    inkFaint: Spectra.lInkFaint,
    onAccent: Spectra.lInkOnAccent,
    panelWash: [Color(0xFFFFFFFF), Color(0xFFF1F4F8)],
    accentSweep: [Spectra.lCyan, Spectra.violetDeep],
    pageWash: [Color(0xFFFFFFFF), Spectra.lAbyss, Color(0xFFF1F4F8)],
    isDark: false,
  );

  static SpectraColors of(BuildContext context) =>
      Theme.of(context).brightness == Brightness.dark ? dark : light;
}

/// Named accents, mirroring the web `Accent` union.
enum Accent { cyan, violet, alert, warn, ok, faint }

Color accentColor(Accent a, SpectraColors c) => switch (a) {
      Accent.cyan => c.cyan,
      Accent.violet => c.violet,
      Accent.alert => c.alert,
      Accent.warn => c.warn,
      Accent.ok => c.ok,
      Accent.faint => c.inkFaint,
    };

ThemeData buildTheme(Brightness brightness) {
  final c =
      brightness == Brightness.dark ? SpectraColors.dark : SpectraColors.light;

  return ThemeData(
    useMaterial3: true,
    brightness: brightness,
    scaffoldBackgroundColor: c.ground,
    canvasColor: c.ground,
    colorScheme: ColorScheme.fromSeed(
      seedColor: c.cyan,
      brightness: brightness,
    ).copyWith(
      primary: c.cyan,
      onPrimary: c.onAccent,
      secondary: c.violet,
      error: c.alert,
      surface: c.surface,
      onSurface: c.ink,
    ),
    fontFamily: 'Roboto',
    textSelectionTheme: TextSelectionThemeData(
      selectionColor: c.cyan.withValues(alpha: 0.30),
      cursorColor: c.cyan,
    ),
    dividerTheme: DividerThemeData(color: c.edgeSoft, thickness: 1, space: 1),
    scrollbarTheme: ScrollbarThemeData(
      thumbColor: WidgetStatePropertyAll(c.edge),
      thickness: const WidgetStatePropertyAll(6),
      radius: const Radius.circular(999),
    ),
  );
}

// ---------------------------------------------------------------------------
// Type — the web's utility classes, as reusable styles
// ---------------------------------------------------------------------------

/// `.label-eyebrow` — 11px, semibold, uppercase, tracking 0.18em.
TextStyle eyebrowStyle(SpectraColors c, {Color? color}) => TextStyle(
      color: color ?? c.inkFaint,
      fontSize: 11,
      fontWeight: FontWeight.w600,
      letterSpacing: 2.0,
      height: 1.4,
    );

/// `.readout` — monospace 12px, wide tracking. Telemetry, coordinates, hashes.
TextStyle readoutStyle(SpectraColors c, {Color? color}) => TextStyle(
      color: color ?? c.inkFaint,
      fontSize: 12,
      fontFamily: 'monospace',
      letterSpacing: 0.4,
      height: 1.5,
    );

/// Page title — `text-3xl/4xl font-black tracking-tight`.
TextStyle titleStyle(SpectraColors c) => TextStyle(
      color: c.ink,
      fontSize: 30,
      fontWeight: FontWeight.w900,
      letterSpacing: -0.6,
      height: 1.1,
    );

TextStyle bodyStyle(SpectraColors c, {Color? color, double size = 14}) =>
    TextStyle(color: color ?? c.inkSoft, fontSize: size, height: 1.6);
