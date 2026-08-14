import 'dart:async';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../l10n/strings_ku.dart';
import '../services/native_bridge.dart';
import '../theme/app_theme.dart';
import '../widgets/info_sheets.dart';
import '../widgets/permission_tile.dart';
import 'settings_screen.dart';

class HomeScreen extends StatefulWidget {
  const HomeScreen({super.key});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen>
    with WidgetsBindingObserver, SingleTickerProviderStateMixin {
  AppStatus _status = AppStatus.empty;
  Timer? _poll;
  late AnimationController _pulseController;
  int _testLikeCount = 0;
  int _controlMode = 2; // 0 = Hand, 1 = Eye, 2 = Both

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _pulseController = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 2200),
    )..repeat(reverse: true);
    _refresh();
    _loadPrefs();
    _poll = Timer.periodic(const Duration(seconds: 2), (_) => _refresh());
  }

  Future<void> _loadPrefs() async {
    try {
      final p = await NativeBridge.instance.getPrefs();
      if (mounted && p.containsKey('control_mode')) {
        setState(() => _controlMode = (p['control_mode'] as num).toInt());
      }
    } catch (_) {}
  }

  Future<void> _setMode(int mode) async {
    HapticFeedback.lightImpact();
    setState(() => _controlMode = mode);
    await NativeBridge.instance.setPref('control_mode', mode);
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) _refresh();
  }

  @override
  void dispose() {
    _poll?.cancel();
    _pulseController.dispose();
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  Future<void> _refresh() async {
    try {
      final s = await NativeBridge.instance.status();
      if (mounted) setState(() => _status = s);
    } catch (_) {/* channel not ready */}
  }

  Future<void> _toggle() async {
    HapticFeedback.mediumImpact();
    if (_status.running) {
      await NativeBridge.instance.stopTracking();
    } else {
      if (!_status.allGranted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            backgroundColor: AppColors.bgSurfaceElevated,
            behavior: SnackBarBehavior.floating,
            shape: RoundedRectangleBorder(
              borderRadius: BorderRadius.circular(14),
              side: const BorderSide(color: AppColors.borderGlass),
            ),
            content: const Text(
              L.homeNeedPerms,
              style: TextStyle(color: AppColors.textPrimary, fontWeight: FontWeight.bold),
            ),
          ),
        );
        return;
      }
      await NativeBridge.instance.startTracking();
    }
    await Future.delayed(const Duration(milliseconds: 400));
    _refresh();
  }

  @override
  Widget build(BuildContext context) {
    final running = _status.running;
    return Scaffold(
      backgroundColor: AppColors.bg,
      body: SafeArea(
        child: RefreshIndicator(
          color: AppColors.primary,
          backgroundColor: AppColors.bgSurfaceElevated,
          onRefresh: _refresh,
          child: ListView(
            padding: const EdgeInsets.fromLTRB(20, 16, 20, 40),
            children: [
              _header(),
              const SizedBox(height: 18),
              _modeSelector(),
              const SizedBox(height: 24),
              _powerSection(running),
              const SizedBox(height: 26),
              _quickGesturesBar(),
              const SizedBox(height: 24),
              _practiceTestCard(),
              const SizedBox(height: 28),
              _sectionTitle(L.permTitle),
              const SizedBox(height: 14),
              _permissions(),
              const SizedBox(height: 24),
              _actionsRow(),
            ],
          ),
        ),
      ),
    );
  }

  Widget _modeSelector() {
    return Container(
      padding: const EdgeInsets.all(6),
      decoration: BoxDecoration(
        color: AppColors.bgSurfaceElevated,
        borderRadius: BorderRadius.circular(20),
        border: Border.all(color: AppColors.borderGlass),
      ),
      child: Row(
        children: [
          _modeButton(0, '🖐️ دەست', AppColors.primaryGlow),
          const SizedBox(width: 6),
          _modeButton(1, '👁️ چاو', AppColors.accent),
          const SizedBox(width: 6),
          _modeButton(2, '⚡ هەردووکیان', AppColors.likeHeart),
        ],
      ),
    );
  }

  Widget _modeButton(int mode, String label, Color glowColor) {
    final isSelected = _controlMode == mode;
    return Expanded(
      child: GestureDetector(
        onTap: () => _setMode(mode),
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 250),
          curve: Curves.easeOutCubic,
          padding: const EdgeInsets.symmetric(vertical: 12),
          decoration: BoxDecoration(
            color: isSelected ? glowColor.withValues(alpha: 0.20) : Colors.transparent,
            borderRadius: BorderRadius.circular(16),
            border: Border.all(
              color: isSelected ? glowColor : Colors.transparent,
              width: 1.5,
            ),
            boxShadow: isSelected
                ? [
                    BoxShadow(
                      color: glowColor.withValues(alpha: 0.25),
                      blurRadius: 12,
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

  Widget _header() {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
      decoration: BoxDecoration(
        color: AppColors.bgSurface.withValues(alpha: 0.8),
        borderRadius: BorderRadius.circular(22),
        border: Border.all(color: AppColors.borderGlass),
      ),
      child: Row(
        children: [
          Container(
            width: 44,
            height: 44,
            decoration: BoxDecoration(
              gradient: AppTheme.gradientPrimary,
              borderRadius: BorderRadius.circular(14),
              boxShadow: [
                BoxShadow(
                  color: AppColors.primary.withValues(alpha: 0.4),
                  blurRadius: 14,
                  offset: const Offset(0, 4),
                ),
              ],
            ),
            child: const Icon(Icons.gesture_rounded, color: Colors.white, size: 24),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: const [
                Text(
                  L.appName,
                  style: TextStyle(
                    fontSize: 19,
                    fontWeight: FontWeight.w800,
                    color: AppColors.textPrimary,
                    letterSpacing: -0.3,
                  ),
                ),
                SizedBox(height: 2),
                Text(
                  L.tagline,
                  style: TextStyle(fontSize: 11, color: AppColors.textSecondary),
                  maxLines: 1,
                  overflow: TextOverflow.ellipsis,
                ),
              ],
            ),
          ),
          IconButton(
            onPressed: () => Navigator.push(
              context,
              MaterialPageRoute(builder: (_) => const SettingsScreen()),
            ),
            icon: Container(
              padding: const EdgeInsets.all(8),
              decoration: BoxDecoration(
                color: AppColors.bgGlass,
                shape: BoxShape.circle,
                border: Border.all(color: AppColors.borderLight),
              ),
              child: const Icon(Icons.tune_rounded, color: AppColors.textPrimary, size: 20),
            ),
          ),
        ],
      ),
    );
  }

  Widget _powerSection(bool running) {
    return Center(
      child: Column(
        children: [
          GestureDetector(
            onTap: _toggle,
            child: AnimatedBuilder(
              animation: _pulseController,
              builder: (context, child) {
                final scale = running ? 1.0 + (_pulseController.value * 0.04) : 1.0;
                return Transform.scale(
                  scale: scale,
                  child: Container(
                    width: 210,
                    height: 210,
                    decoration: BoxDecoration(
                      shape: BoxShape.circle,
                      gradient: running ? AppTheme.gradientActive : AppTheme.gradientPrimary,
                      boxShadow: AppTheme.powerGlow(running),
                      border: Border.all(
                        color: Colors.white.withValues(alpha: running ? 0.35 : 0.2),
                        width: 4,
                      ),
                    ),
                    child: Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      children: [
                        Icon(
                          running ? Icons.stop_circle_outlined : Icons.power_settings_new_rounded,
                          size: 68,
                          color: Colors.white,
                        ),
                        const SizedBox(height: 6),
                        Text(
                          running ? L.homeStop : L.homeStart,
                          style: const TextStyle(
                            color: Colors.white,
                            fontSize: 17,
                            fontWeight: FontWeight.w800,
                            letterSpacing: -0.2,
                          ),
                        ),
                      ],
                    ),
                  ),
                );
              },
            ),
          ),
          const SizedBox(height: 18),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
            decoration: BoxDecoration(
              color: (running ? AppColors.success : AppColors.bgSurfaceElevated)
                  .withValues(alpha: 0.15),
              borderRadius: BorderRadius.circular(20),
              border: Border.all(
                color: (running ? AppColors.success : AppColors.borderGlass)
                    .withValues(alpha: 0.5),
              ),
            ),
            child: Row(
              mainAxisSize: MainAxisSize.min,
              children: [
                Container(
                  width: 8,
                  height: 8,
                  decoration: BoxDecoration(
                    shape: BoxShape.circle,
                    color: running ? AppColors.success : AppColors.textMuted,
                    boxShadow: running
                        ? [
                            BoxShadow(
                              color: AppColors.success.withValues(alpha: 0.8),
                              blurRadius: 8,
                              spreadRadius: 2,
                            ),
                          ]
                        : null,
                  ),
                ),
                const SizedBox(width: 8),
                Text(
                  running ? L.homeActive : L.homeInactive,
                  style: TextStyle(
                    color: running ? AppColors.success : AppColors.textSecondary,
                    fontWeight: FontWeight.w700,
                    fontSize: 13,
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _quickGesturesBar() {
    final chips = [
      {'emoji': '❤️', 'title': 'لایک', 'desc': 'گەورە+ناوەڕاست', 'color': AppColors.likeHeart},
      {'emoji': '⬇️', 'title': 'خوارێ', 'desc': 'چاوی چەپ 😉', 'color': AppColors.primaryGlow},
      {'emoji': '⬆️', 'title': 'سەرێ', 'desc': 'چاوی ڕاست 😉', 'color': AppColors.accent},
      {'emoji': '↔️', 'title': 'سویپ', 'desc': 'گەورە+ئەنگوستیلە', 'color': AppColors.accentAlt},
      {'emoji': '👁️', 'title': 'ڕاگرتن', 'desc': 'هەردوو چاو', 'color': AppColors.warning},
    ];

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: const [
            Text(
              'ئاماژە سەرەکییەکان',
              style: TextStyle(fontSize: 15, fontWeight: FontWeight.bold, color: AppColors.textPrimary),
            ),
            Text(
              'تیکتۆک و ئینستاگرام ⚡',
              style: TextStyle(fontSize: 12, color: AppColors.accent, fontWeight: FontWeight.w600),
            ),
          ],
        ),
        const SizedBox(height: 12),
        Row(
          children: chips.map((c) {
            return Expanded(
              child: Container(
                margin: const EdgeInsets.symmetric(horizontal: 4),
                padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 6),
                decoration: BoxDecoration(
                  color: AppColors.bgSurfaceElevated,
                  borderRadius: BorderRadius.circular(16),
                  border: Border.all(color: AppColors.borderGlass),
                ),
                child: Column(
                  children: [
                    Text(c['emoji'] as String, style: const TextStyle(fontSize: 22)),
                    const SizedBox(height: 4),
                    Text(
                      c['title'] as String,
                      style: const TextStyle(
                        fontSize: 12,
                        fontWeight: FontWeight.bold,
                        color: AppColors.textPrimary,
                      ),
                    ),
                    const SizedBox(height: 2),
                    Text(
                      c['desc'] as String,
                      style: TextStyle(
                        fontSize: 9,
                        color: c['color'] as Color,
                        fontWeight: FontWeight.w600,
                      ),
                      textAlign: TextAlign.center,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                    ),
                  ],
                ),
              ),
            );
          }).toList(),
        ),
      ],
    );
  }

  Widget _practiceTestCard() {
    return Container(
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [
            AppColors.bgSurfaceElevated,
            AppColors.primary.withValues(alpha: 0.12),
          ],
        ),
        borderRadius: BorderRadius.circular(22),
        border: Border.all(color: AppColors.primary.withValues(alpha: 0.3)),
      ),
      child: Row(
        children: [
          GestureDetector(
            onTap: () {
              HapticFeedback.lightImpact();
              setState(() => _testLikeCount++);
            },
            child: Container(
              width: 56,
              height: 56,
              decoration: BoxDecoration(
                gradient: AppTheme.gradientHeart,
                shape: BoxShape.circle,
                boxShadow: [
                  BoxShadow(
                    color: AppColors.likeHeart.withValues(alpha: 0.4),
                    blurRadius: 14,
                    offset: const Offset(0, 4),
                  ),
                ],
              ),
              child: const Icon(Icons.favorite_rounded, color: Colors.white, size: 30),
            ),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                const Text(
                  'تاقیکردنەوەی لایک لەناو ئەپ',
                  style: TextStyle(
                    fontWeight: FontWeight.bold,
                    fontSize: 14,
                    color: AppColors.textPrimary,
                  ),
                ),
                const SizedBox(height: 3),
                const Text(
                  'پەنجەی گەورە و ناوەڕاست بلکێنە یان دابگرە بۆ لایک',
                  style: TextStyle(color: AppColors.textSecondary, fontSize: 11),
                ),
              ],
            ),
          ),
          if (_testLikeCount > 0)
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
              decoration: BoxDecoration(
                color: AppColors.likeHeart.withValues(alpha: 0.2),
                borderRadius: BorderRadius.circular(12),
                border: Border.all(color: AppColors.likeHeart.withValues(alpha: 0.4)),
              ),
              child: Text(
                '$_testLikeCount ❤️',
                style: const TextStyle(
                  color: AppColors.likeHeart,
                  fontWeight: FontWeight.bold,
                  fontSize: 13,
                ),
              ),
            ),
        ],
      ),
    );
  }

  Widget _permissions() {
    return Column(
      children: [
        PermissionTile(
          icon: Icons.camera_alt_rounded,
          title: L.permCamera,
          desc: L.permCameraDesc,
          granted: _status.camera,
          onFix: () async {
            await NativeBridge.instance.requestCamera();
            _refresh();
          },
        ),
        PermissionTile(
          icon: Icons.mic_rounded,
          title: L.permMicrophone,
          desc: L.permMicrophoneDesc,
          granted: _status.microphone,
          onFix: () async {
            await NativeBridge.instance.requestMicrophone();
            _refresh();
          },
        ),
        PermissionTile(
          icon: Icons.layers_rounded,
          title: L.permOverlay,
          desc: L.permOverlayDesc,
          granted: _status.overlay,
          onFix: () => NativeBridge.instance.openOverlaySettings(),
        ),
        PermissionTile(
          icon: Icons.accessibility_new_rounded,
          title: L.permAccessibility,
          desc: L.permAccessibilityDesc,
          granted: _status.accessibility,
          onFix: () => NativeBridge.instance.openAccessibilitySettings(),
        ),
        PermissionTile(
          icon: Icons.notifications_active_rounded,
          title: L.permNotifications,
          desc: L.permNotificationsDesc,
          granted: _status.notifications,
          onFix: () async {
            await NativeBridge.instance.requestNotifications();
            _refresh();
          },
        ),
      ],
    );
  }

  Widget _actionsRow() {
    return Row(
      children: [
        Expanded(
          child: _actionCard(
            Icons.menu_book_rounded,
            L.homeGuide,
            AppColors.primary,
            () => showGuideSheet(context),
          ),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: _actionCard(
            Icons.privacy_tip_rounded,
            L.homePrivacy,
            AppColors.accent,
            () => showPrivacySheet(context),
          ),
        ),
      ],
    );
  }

  Widget _actionCard(IconData icon, String label, Color color, VoidCallback onTap) {
    return InkWell(
      borderRadius: BorderRadius.circular(20),
      onTap: onTap,
      child: Container(
        padding: const EdgeInsets.symmetric(vertical: 18),
        decoration: BoxDecoration(
          color: AppColors.bgSurfaceElevated,
          borderRadius: BorderRadius.circular(20),
          border: Border.all(color: AppColors.borderGlass),
        ),
        child: Column(
          children: [
            Container(
              padding: const EdgeInsets.all(10),
              decoration: BoxDecoration(
                color: color.withValues(alpha: 0.15),
                shape: BoxShape.circle,
              ),
              child: Icon(icon, color: color, size: 22),
            ),
            const SizedBox(height: 10),
            Text(
              label,
              textAlign: TextAlign.center,
              style: const TextStyle(
                fontWeight: FontWeight.w700,
                fontSize: 13,
                color: AppColors.textPrimary,
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _sectionTitle(String t) => Align(
        alignment: Alignment.centerRight,
        child: Text(
          t,
          style: const TextStyle(
            fontSize: 17,
            fontWeight: FontWeight.w800,
            color: AppColors.textPrimary,
          ),
        ),
      );
}

