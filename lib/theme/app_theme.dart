import 'package:flutter/material.dart';

/// Clean, modern light palette — white surfaces on a soft grey canvas with a
/// single indigo brand accent.
class AppColors {
  static const bg = Color(0xFFF3F4FA); // soft grey canvas
  static const surface = Color(0xFFFFFFFF); // cards
  static const surfaceAlt = Color(0xFFEDEEF6);
  static const primary = Color(0xFF635BFF); // indigo brand
  static const accent = Color(0xFF635BFF);
  static const success = Color(0xFF12B76A);
  static const warning = Color(0xFFF79009);
  static const danger = Color(0xFFEF4444);
  static const textPrimary = Color(0xFF15151E);
  static const textMuted = Color(0xFF6B7280);

  static const cardShadow = Color(0x14101828); // very soft
}

class AppTheme {
  static ThemeData light() {
    final base = ThemeData.light(useMaterial3: true);
    return base.copyWith(
      scaffoldBackgroundColor: AppColors.bg,
      colorScheme: base.colorScheme.copyWith(
        primary: AppColors.primary,
        secondary: AppColors.accent,
        surface: AppColors.surface,
        error: AppColors.danger,
        brightness: Brightness.light,
      ),
      textTheme: base.textTheme.apply(
        bodyColor: AppColors.textPrimary,
        displayColor: AppColors.textPrimary,
      ),
      cardTheme: CardThemeData(
        color: AppColors.surface,
        elevation: 0,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: Colors.transparent,
        foregroundColor: AppColors.textPrimary,
        elevation: 0,
        centerTitle: true,
      ),
    );
  }

  static const gradient = LinearGradient(
    begin: Alignment.topLeft,
    end: Alignment.bottomRight,
    colors: [Color(0xFF635BFF), Color(0xFF9B8CFF)],
  );

  /// Reusable soft card shadow for the modern look.
  static List<BoxShadow> get softShadow => const [
        BoxShadow(
          color: AppColors.cardShadow,
          blurRadius: 18,
          offset: Offset(0, 6),
        ),
      ];
}
