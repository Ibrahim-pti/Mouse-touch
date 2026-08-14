import 'package:flutter/material.dart';

/// Ultra-modern dark palette with luminous gradients, glassmorphism surfaces,
/// and cyber-modern neon accents.
class AppColors {
  static const bg = Color(0xFF0B0D14); // Deep obsidian canvas
  static const bgSurface = Color(0xFF131722); // Card surface
  static const bgSurfaceElevated = Color(0xFF1C2233); // Elevated glass card
  static const bgGlass = Color(0x3328324E); // Translucent glass

  // Neon & Brand Accents
  static const primary = Color(0xFF6366F1); // Electric Indigo
  static const primaryGlow = Color(0xFF818CF8);
  static const secondary = Color(0xFFA855F7); // Neon Purple
  static const accent = Color(0xFF06B6D4); // Cyber Cyan
  static const accentAlt = Color(0xFF38BDF8); // Sky Cyan
  static const likeHeart = Color(0xFFFF2D55); // Vibrant TikTok / Instagram Heart Red-Pink
  static const success = Color(0xFF10B981); // Emerald Glow
  static const warning = Color(0xFFF59E0B);
  static const danger = Color(0xFFEF4444);

  // Text Colors
  static const textPrimary = Color(0xFFF8FAFC); // Crisp white
  static const textSecondary = Color(0xFF94A3B8); // Muted slate
  static const textMuted = Color(0xFF64748B);

  // Borders & Glows
  static const borderLight = Color(0x26FFFFFF);
  static const borderGlass = Color(0x33475569);
}

class AppTheme {
  static ThemeData dark() {
    final base = ThemeData.dark(useMaterial3: true);
    return base.copyWith(
      scaffoldBackgroundColor: AppColors.bg,
      colorScheme: base.colorScheme.copyWith(
        primary: AppColors.primary,
        secondary: AppColors.secondary,
        surface: AppColors.bgSurface,
        error: AppColors.danger,
        brightness: Brightness.dark,
      ),
      textTheme: base.textTheme.apply(
        bodyColor: AppColors.textPrimary,
        displayColor: AppColors.textPrimary,
        fontFamily: 'sans-serif',
      ),
      cardTheme: CardThemeData(
        color: AppColors.bgSurface,
        elevation: 0,
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(22),
          side: const BorderSide(color: AppColors.borderGlass, width: 1),
        ),
      ),
      appBarTheme: const AppBarTheme(
        backgroundColor: Colors.transparent,
        foregroundColor: AppColors.textPrimary,
        elevation: 0,
        centerTitle: true,
        titleTextStyle: TextStyle(
          fontSize: 19,
          fontWeight: FontWeight.w700,
          color: AppColors.textPrimary,
        ),
      ),
    );
  }

  static const gradientPrimary = LinearGradient(
    begin: Alignment.topLeft,
    end: Alignment.bottomRight,
    colors: [Color(0xFF6366F1), Color(0xFFA855F7), Color(0xFFEC4899)],
  );

  static const gradientActive = LinearGradient(
    begin: Alignment.topLeft,
    end: Alignment.bottomRight,
    colors: [Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFF3B82F6)],
  );

  static const gradientHeart = LinearGradient(
    begin: Alignment.topLeft,
    end: Alignment.bottomRight,
    colors: [Color(0xFFFF2D55), Color(0xFFFF6482)],
  );

  static List<BoxShadow> get cardGlow => [
        BoxShadow(
          color: AppColors.primary.withValues(alpha: 0.15),
          blurRadius: 24,
          offset: const Offset(0, 8),
        ),
      ];

  static List<BoxShadow> powerGlow(bool active) => [
        BoxShadow(
          color: (active ? AppColors.success : AppColors.primary)
              .withValues(alpha: active ? 0.55 : 0.40),
          blurRadius: active ? 50 : 35,
          spreadRadius: active ? 6 : 2,
        ),
      ];
}

