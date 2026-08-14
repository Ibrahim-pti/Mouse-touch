import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../l10n/strings_ku.dart';
import '../services/native_bridge.dart';
import '../theme/app_theme.dart';

class SettingsScreen extends StatefulWidget {
  const SettingsScreen({super.key});

  @override
  State<SettingsScreen> createState() => _SettingsScreenState();
}

class _SettingsScreenState extends State<SettingsScreen> {
  // Native pref keys (must match Prefs.kt).
  static const _kSensitivity = 'sensitivity';
  static const _kSmoothing = 'smoothing';
  static const _kPinch = 'pinch_threshold';
  static const _kCursorSize = 'cursor_size';
  static const _kScrollSpeed = 'scroll_speed';
  static const _kMirror = 'mirror';
  static const _kHaptics = 'haptics';
  static const _kBatterySaver = 'battery_saver';
  static const _kControlMode = 'control_mode';
  static const _kVoiceControl = 'voice_control';

  double _sensitivity = 1.3;
  double _smoothing = 0.35;
  double _pinch = 0.065;
  double _cursorSize = 30;
  double _scrollSpeed = 0.48;
  bool _mirror = true;
  bool _haptics = true;
  bool _batterySaver = true;
  bool _voiceControl = true;
  int _controlMode = 2;
  bool _loaded = false;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final p = await NativeBridge.instance.getPrefs();
    setState(() {
      _sensitivity = _d(p[_kSensitivity], 1.3);
      _smoothing = _d(p[_kSmoothing], 0.35);
      _pinch = _d(p[_kPinch], 0.065);
      _cursorSize = _d(p[_kCursorSize], 30);
      _scrollSpeed = _d(p[_kScrollSpeed], 0.48);
      _mirror = p[_kMirror] == true;
      _haptics = p[_kHaptics] != false;
      _batterySaver = p[_kBatterySaver] != false;
      _voiceControl = p[_kVoiceControl] != false;
      _controlMode = (p[_kControlMode] as num?)?.toInt() ?? 2;
      _loaded = true;
    });
  }

  double _d(Object? v, double def) => v is num ? v.toDouble() : def;

  Future<void> _set(String key, Object value) =>
      NativeBridge.instance.setPref(key, value);

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: AppColors.bg,
      appBar: AppBar(
        title: const Text(
          L.setTitle,
          style: TextStyle(fontWeight: FontWeight.w800, fontSize: 18),
        ),
      ),
      body: !_loaded
          ? const Center(child: CircularProgressIndicator(color: AppColors.primary))
          : ListView(
              padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 12),
              children: [
                _groupHeader('شێوازی کۆنترۆڵکردنی سەرەکی', Icons.tune_rounded),
                _modeSelectorCard(),
                const SizedBox(height: 16),
                _groupHeader('کۆنترۆڵی کێرسەر و جوڵە', Icons.mouse_rounded),
                _sliderCard(
                  title: L.setSensitivity,
                  desc: L.setSensitivityDesc,
                  value: _sensitivity,
                  min: 0.5,
                  max: 3.0,
                  badge: '${_sensitivity.toStringAsFixed(1)}x',
                  onChange: (v) => setState(() => _sensitivity = v),
                  onCommit: () => _set(_kSensitivity, _sensitivity),
                ),
                _sliderCard(
                  title: L.setSmoothing,
                  desc: L.setSmoothingDesc,
                  value: _smoothing,
                  min: 0.05,
                  max: 0.9,
                  badge: '${(_smoothing * 100).toInt()}%',
                  onChange: (v) => setState(() => _smoothing = v),
                  onCommit: () => _set(_kSmoothing, _smoothing),
                ),
                _sliderCard(
                  title: L.setCursorSize,
                  desc: 'قەبارەی بازنەی ئاماژەدەری سەر شاشە',
                  value: _cursorSize,
                  min: 16,
                  max: 60,
                  badge: '${_cursorSize.toInt()} dp',
                  onChange: (v) => setState(() => _cursorSize = v),
                  onCommit: () => _set(_kCursorSize, _cursorSize),
                ),
                const SizedBox(height: 16),
                _groupHeader('ئاماژەکانی تیکتۆک، ئینستاگرام و سکڕۆڵ', Icons.touch_app_rounded),
                _sliderCard(
                  title: L.setPinch,
                  desc: L.setPinchDesc,
                  value: _pinch,
                  min: 0.03,
                  max: 0.12,
                  badge: (_pinch * 100).toStringAsFixed(1),
                  accentColor: AppColors.likeHeart,
                  onChange: (v) => setState(() => _pinch = v),
                  onCommit: () => _set(_kPinch, _pinch),
                ),
                _sliderCard(
                  title: L.setScrollSpeed,
                  desc: 'خێرایی و مەودای سکڕۆڵ لە تیکتۆک و ئینستاگرام',
                  value: _scrollSpeed,
                  min: 0.2,
                  max: 0.8,
                  badge: '${(_scrollSpeed * 100).toInt()}%',
                  accentColor: AppColors.accent,
                  onChange: (v) => setState(() => _scrollSpeed = v),
                  onCommit: () => _set(_kScrollSpeed, _scrollSpeed),
                ),
                const SizedBox(height: 16),
                _groupHeader('تایبەتمەندییە گشتییەکان، دەنگ و وزە', Icons.settings_suggest_rounded),
                _switchCard(
                  title: L.setVoiceControl,
                  desc: L.setVoiceControlDesc,
                  value: _voiceControl,
                  onChange: (v) {
                    setState(() => _voiceControl = v);
                    _set(_kVoiceControl, v);
                  },
                ),
                _switchCard(
                  title: L.setBatterySaver,
                  desc: L.setBatterySaverDesc,
                  value: _batterySaver,
                  onChange: (v) {
                    setState(() => _batterySaver = v);
                    _set(_kBatterySaver, v);
                  },
                ),
                _switchCard(
                  title: L.setMirror,
                  desc: L.setMirrorDesc,
                  value: _mirror,
                  onChange: (v) {
                    setState(() => _mirror = v);
                    _set(_kMirror, v);
                  },
                ),
                _switchCard(
                  title: L.setHaptics,
                  desc: 'لەرینەوەی مۆبایل لەکاتی لایک کردن، کلیک و سکڕۆڵ',
                  value: _haptics,
                  onChange: (v) {
                    setState(() => _haptics = v);
                    _set(_kHaptics, v);
                  },
                ),
                const SizedBox(height: 30),
              ],
            ),
    );
  }

  Widget _groupHeader(String title, IconData icon) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 10, top: 4),
      child: Row(
        children: [
          Icon(icon, size: 18, color: AppColors.primaryGlow),
          const SizedBox(width: 8),
          Text(
            title,
            style: const TextStyle(
              fontSize: 14,
              fontWeight: FontWeight.w700,
              color: AppColors.textSecondary,
            ),
          ),
        ],
      ),
    );
  }

  Widget _sliderCard({
    required String title,
    required String desc,
    required double value,
    required double min,
    required double max,
    required String badge,
    Color accentColor = AppColors.primary,
    required ValueChanged<double> onChange,
    required VoidCallback onCommit,
  }) {
    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      padding: const EdgeInsets.fromLTRB(16, 14, 16, 8),
      decoration: BoxDecoration(
        color: AppColors.bgSurfaceElevated,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: AppColors.borderGlass),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(
                  title,
                  style: const TextStyle(
                    fontWeight: FontWeight.bold,
                    fontSize: 14,
                    color: AppColors.textPrimary,
                  ),
                ),
              ),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                decoration: BoxDecoration(
                  color: accentColor.withValues(alpha: 0.15),
                  borderRadius: BorderRadius.circular(8),
                  border: Border.all(color: accentColor.withValues(alpha: 0.3)),
                ),
                child: Text(
                  badge,
                  style: TextStyle(
                    color: accentColor,
                    fontWeight: FontWeight.w800,
                    fontSize: 11,
                  ),
                ),
              ),
            ],
          ),
          if (desc.isNotEmpty) ...[
            const SizedBox(height: 4),
            Text(
              desc,
              style: const TextStyle(color: AppColors.textSecondary, fontSize: 11),
            ),
          ],
          SliderTheme(
            data: SliderTheme.of(context).copyWith(
              activeTrackColor: accentColor,
              inactiveTrackColor: AppColors.bgGlass,
              thumbColor: Colors.white,
              overlayColor: accentColor.withValues(alpha: 0.2),
              trackHeight: 5,
            ),
            child: Slider(
              value: value.clamp(min, max),
              min: min,
              max: max,
              onChanged: (v) {
                HapticFeedback.selectionClick();
                onChange(v);
              },
              onChangeEnd: (_) => onCommit(),
            ),
          ),
        ],
      ),
    );
  }

  Widget _switchCard({
    required String title,
    required String desc,
    required bool value,
    required ValueChanged<bool> onChange,
  }) {
    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
      decoration: BoxDecoration(
        color: AppColors.bgSurfaceElevated,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: AppColors.borderGlass),
      ),
      child: SwitchListTile(
        contentPadding: EdgeInsets.zero,
        activeThumbColor: AppColors.success,
        activeTrackColor: AppColors.success.withValues(alpha: 0.4),
        inactiveTrackColor: AppColors.bgGlass,
        title: Text(
          title,
          style: const TextStyle(
            fontWeight: FontWeight.bold,
            fontSize: 14,
            color: AppColors.textPrimary,
          ),
        ),
        subtitle: desc.isEmpty
            ? null
            : Padding(
                padding: const EdgeInsets.only(top: 2),
                child: Text(
                  desc,
                  style: const TextStyle(color: AppColors.textSecondary, fontSize: 11),
                ),
              ),
        value: value,
        onChanged: (v) {
          HapticFeedback.lightImpact();
          onChange(v);
        },
      ),
    );
  }

  Widget _modeSelectorCard() {
    return Container(
      margin: const EdgeInsets.only(bottom: 12),
      padding: const EdgeInsets.all(6),
      decoration: BoxDecoration(
        color: AppColors.bgSurfaceElevated,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: AppColors.borderGlass),
      ),
      child: Row(
        children: [
          _modeBtn(0, '🖐️ دەست', AppColors.primaryGlow),
          const SizedBox(width: 6),
          _modeBtn(1, '👁️ چاو', AppColors.accent),
          const SizedBox(width: 6),
          _modeBtn(2, '⚡ هەردووکیان', AppColors.likeHeart),
        ],
      ),
    );
  }

  Widget _modeBtn(int mode, String label, Color glowColor) {
    final isSelected = _controlMode == mode;
    return Expanded(
      child: GestureDetector(
        onTap: () {
          HapticFeedback.selectionClick();
          setState(() => _controlMode = mode);
          _set(_kControlMode, mode);
        },
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 220),
          curve: Curves.easeOutCubic,
          padding: const EdgeInsets.symmetric(vertical: 12),
          decoration: BoxDecoration(
            color: isSelected ? glowColor.withValues(alpha: 0.22) : Colors.transparent,
            borderRadius: BorderRadius.circular(16),
            border: Border.all(
              color: isSelected ? glowColor : Colors.transparent,
              width: 1.5,
            ),
            boxShadow: isSelected
                ? [
                    BoxShadow(
                      color: glowColor.withValues(alpha: 0.3),
                      blurRadius: 10,
                      spreadRadius: 1,
                    )
                  ]
                : null,
          ),
          child: Text(
            label,
            textAlign: TextAlign.center,
            style: TextStyle(
              fontSize: 13,
              fontWeight: isSelected ? FontWeight.w800 : FontWeight.w600,
              color: isSelected ? Colors.white : AppColors.textSecondary,
            ),
          ),
        ),
      ),
    );
  }
}

