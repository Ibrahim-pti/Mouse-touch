import 'package:flutter/material.dart';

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

  double _sensitivity = 1.3;
  double _smoothing = 0.35;
  double _pinch = 0.06;
  double _cursorSize = 30;
  double _scrollSpeed = 0.45;
  bool _mirror = true;
  bool _haptics = true;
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
      _pinch = _d(p[_kPinch], 0.06);
      _cursorSize = _d(p[_kCursorSize], 30);
      _scrollSpeed = _d(p[_kScrollSpeed], 0.45);
      _mirror = p[_kMirror] == true;
      _haptics = p[_kHaptics] != false;
      _loaded = true;
    });
  }

  double _d(Object? v, double def) =>
      v is num ? v.toDouble() : def;

  Future<void> _set(String key, Object value) =>
      NativeBridge.instance.setPref(key, value);

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text(L.setTitle)),
      body: !_loaded
          ? const Center(child: CircularProgressIndicator())
          : ListView(
              padding: const EdgeInsets.all(20),
              children: [
                _slider(
                  L.setSensitivity,
                  L.setSensitivityDesc,
                  _sensitivity,
                  0.5,
                  3.0,
                  (v) => setState(() => _sensitivity = v),
                  () => _set(_kSensitivity, _sensitivity),
                ),
                _slider(
                  L.setSmoothing,
                  L.setSmoothingDesc,
                  _smoothing,
                  0.05,
                  0.9,
                  (v) => setState(() => _smoothing = v),
                  () => _set(_kSmoothing, _smoothing),
                ),
                _slider(
                  L.setPinch,
                  L.setPinchDesc,
                  _pinch,
                  0.03,
                  0.12,
                  (v) => setState(() => _pinch = v),
                  () => _set(_kPinch, _pinch),
                ),
                _slider(
                  L.setCursorSize,
                  '',
                  _cursorSize,
                  16,
                  60,
                  (v) => setState(() => _cursorSize = v),
                  () => _set(_kCursorSize, _cursorSize),
                ),
                _slider(
                  L.setScrollSpeed,
                  '',
                  _scrollSpeed,
                  0.2,
                  0.8,
                  (v) => setState(() => _scrollSpeed = v),
                  () => _set(_kScrollSpeed, _scrollSpeed),
                ),
                const SizedBox(height: 8),
                _switch(L.setMirror, L.setMirrorDesc, _mirror, (v) {
                  setState(() => _mirror = v);
                  _set(_kMirror, v);
                }),
                _switch(L.setHaptics, '', _haptics, (v) {
                  setState(() => _haptics = v);
                  _set(_kHaptics, v);
                }),
              ],
            ),
    );
  }

  Widget _slider(
    String title,
    String desc,
    double value,
    double min,
    double max,
    ValueChanged<double> onChange,
    VoidCallback onCommit,
  ) {
    return Container(
      margin: const EdgeInsets.only(bottom: 14),
      padding: const EdgeInsets.fromLTRB(16, 14, 16, 6),
      decoration: BoxDecoration(
        color: AppColors.surface,
        borderRadius: BorderRadius.circular(18),
        boxShadow: AppTheme.softShadow,
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Expanded(
                child: Text(title,
                    style: const TextStyle(
                        fontWeight: FontWeight.bold, fontSize: 15)),
              ),
              Text(value.toStringAsFixed(2),
                  style: const TextStyle(color: AppColors.accent)),
            ],
          ),
          if (desc.isNotEmpty)
            Padding(
              padding: const EdgeInsets.only(top: 2),
              child: Text(desc,
                  style: const TextStyle(
                      color: AppColors.textMuted, fontSize: 12)),
            ),
          Slider(
            value: value.clamp(min, max),
            min: min,
            max: max,
            activeColor: AppColors.primary,
            onChanged: onChange,
            onChangeEnd: (_) => onCommit(),
          ),
        ],
      ),
    );
  }

  Widget _switch(
      String title, String desc, bool value, ValueChanged<bool> onChange) {
    return Container(
      margin: const EdgeInsets.only(bottom: 14),
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
      decoration: BoxDecoration(
        color: AppColors.surface,
        borderRadius: BorderRadius.circular(18),
        boxShadow: AppTheme.softShadow,
      ),
      child: SwitchListTile(
        contentPadding: EdgeInsets.zero,
        activeThumbColor: AppColors.success,
        title: Text(title,
            style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
        subtitle: desc.isEmpty
            ? null
            : Text(desc,
                style:
                    const TextStyle(color: AppColors.textMuted, fontSize: 12)),
        value: value,
        onChanged: onChange,
      ),
    );
  }
}
